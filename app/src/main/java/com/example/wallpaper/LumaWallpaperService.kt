package com.example.wallpaper

import android.app.KeyguardManager
import android.app.WallpaperColors
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.util.Log
import android.view.Choreographer
import android.view.SurfaceHolder
import androidx.core.content.ContextCompat
import com.example.LumaSlideApp
import com.example.data.local.AlbumWithSlides
import com.example.data.local.SlideEntity
import com.example.data.model.ScheduleResolver
import com.example.data.model.WallpaperSettings
import java.util.Calendar
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Battery-first Event-Driven Live Wallpaper Engine for Android / Samsung One UI 6.1.
 * Renders smoothly only during active transitions or Home-screen page swipes, then
 * drops completely to 0 FPS (no Choreographer callbacks) so LTPO 120Hz panels drop to 10-24Hz.
 */
class LumaWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = LumaEngine()

    inner class LumaEngine : Engine() {

        private val repository by lazy { (application as LumaSlideApp).container.repository }
        private val renderer = TransitionRenderer()
        private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

        private var settings: WallpaperSettings = WallpaperSettings()
        private var albums: List<AlbumWithSlides> = emptyList()

        private var activeAlbumId: Long? = null
        private var activeSlides: List<SlideEntity> = emptyList()
        private var currentSlideIndex: Int = 0
        private var currentSlideId: Long = -1L

        private var previousBitmap: Bitmap? = null
        private var currentBitmap: Bitmap? = null

        private var surfaceWidth: Int = 0
        private var surfaceHeight: Int = 0
        private var isSurfaceReady: Boolean = false
        private var isEngineVisible: Boolean = false

        private var xOffset: Float = 0.5f
        private var isAnimating: Boolean = false
        private var animStartUptimeMs: Long = 0L
        private var animDurationMs: Long = 950L
        private var animProgress: Float = 1f

        private var lastHandledManualNonce: Long = -1L
        private var lastSwitchEpochMs: Long = 0L
        private var lastUnlockEpochMs: Long = 0L
        private var lastNotifiedColorsAlbumId: Long? = null

        private var decodeJob: Job? = null
        private var receiverRegistered: Boolean = false

        private val keyguardManager by lazy {
            getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        }
        private val powerManager by lazy {
            getSystemService(Context.POWER_SERVICE) as? PowerManager
        }

        private val frameCallback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (!isEngineVisible || !isSurfaceReady || !isAnimating) {
                    isAnimating = false
                    return
                }

                val elapsed = SystemClock.uptimeMillis() - animStartUptimeMs
                val duration = animDurationMs.coerceAtLeast(16L)
                val progress = (elapsed.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                animProgress = progress

                drawSingleFrame(progress)

                if (progress < 1f) {
                    Choreographer.getInstance().postFrameCallback(this)
                } else {
                    // Animation settled -> immediately drop to 0 FPS!
                    finishAnimationAndIdle()
                }
            }
        }

        private val systemEventReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_USER_PRESENT -> handleUserUnlocked()
                    PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> {
                        if (isBatteryConstrained() && isAnimating) {
                            finishAnimationAndIdle()
                        } else if (isEngineVisible) {
                            drawSingleFrame(1f)
                        }
                    }
                }
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            setOffsetNotificationsEnabled(true)

            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            }
            runCatching {
                ContextCompat.registerReceiver(
                    this@LumaWallpaperService,
                    systemEventReceiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                receiverRegistered = true
            }

            engineScope.launch {
                repository.ensureStarterContentSeeded()
                combine(repository.settingsFlow, repository.albumsFlow) { newSettings, newAlbums ->
                    newSettings to newAlbums
                }.collect { (newSettings, newAlbums) ->
                    handleDataUpdate(newSettings, newAlbums)
                }
            }
        }

        override fun onSurfaceCreated(holder: SurfaceHolder?) {
            super.onSurfaceCreated(holder)
            isSurfaceReady = true
        }

        override fun onSurfaceChanged(
            holder: SurfaceHolder?,
            format: Int,
            width: Int,
            height: Int
        ) {
            super.onSurfaceChanged(holder, format, width, height)
            surfaceWidth = width
            surfaceHeight = height
            isSurfaceReady = width > 0 && height > 0
            if (isSurfaceReady) {
                if (currentBitmap == null && activeSlides.isNotEmpty()) {
                    loadSlideAndDisplay(
                        slide = activeSlides[currentSlideIndex.coerceIn(0, activeSlides.lastIndex)],
                        animate = false,
                        albumChanged = true
                    )
                } else {
                    drawSingleFrame(animProgress)
                }
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder?) {
            stopChoreographer()
            isSurfaceReady = false
            super.onSurfaceDestroyed(holder)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            isEngineVisible = visible
            if (!visible) {
                // Zero battery draw when screen is off or user is inside another app
                if (isAnimating) {
                    finishAnimationAndIdle()
                } else {
                    stopChoreographer()
                }
                return
            }

            // Screen or Home became visible -> check Day/Night schedule, interval, or pending manual switch
            val switched = checkScheduleOrIntervalSwitch(allowAnimation = true)
            if (!switched && isSurfaceReady) {
                if (currentBitmap == null && activeSlides.isNotEmpty()) {
                    loadSlideAndDisplay(
                        slide = activeSlides[currentSlideIndex.coerceIn(0, activeSlides.lastIndex)],
                        animate = false,
                        albumChanged = false
                    )
                } else {
                    // Single crisp repaint (also updates Keyguard lock-screen dimming immediately)
                    drawSingleFrame(1f)
                }
            }
        }

        override fun onOffsetsChanged(
            xOffset: Float,
            yOffset: Float,
            xOffsetStep: Float,
            yOffsetStep: Float,
            xPixelOffset: Int,
            yPixelOffset: Int
        ) {
            super.onOffsetsChanged(xOffset, yOffset, xOffsetStep, yOffsetStep, xPixelOffset, yPixelOffset)
            if (!settings.parallaxEnabled || isBatteryConstrained()) return
            if (kotlin.math.abs(this.xOffset - xOffset) > 0.002f) {
                this.xOffset = xOffset
                if (isEngineVisible && isSurfaceReady && !isAnimating) {
                    drawSingleFrame(1f)
                }
            }
        }

        override fun onComputeColors(): WallpaperColors? {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return null
            val bmp = currentBitmap ?: return null
            if (bmp.isRecycled) return null
            return runCatching { WallpaperColors.fromBitmap(bmp) }.getOrNull()
        }

        override fun onDestroy() {
            stopChoreographer()
            decodeJob?.cancel()
            engineScope.cancel()
            if (receiverRegistered) {
                runCatching { unregisterReceiver(systemEventReceiver) }
                receiverRegistered = false
            }
            recycleBitmaps()
            super.onDestroy()
        }

        private fun handleDataUpdate(
            newSettings: WallpaperSettings,
            newAlbums: List<AlbumWithSlides>
        ) {
            val manualTriggered =
                lastHandledManualNonce >= 0L && newSettings.manualTriggerNonce != lastHandledManualNonce
            lastHandledManualNonce = newSettings.manualTriggerNonce

            if (lastSwitchEpochMs == 0L && newSettings.lastSwitchEpochMs > 0L) {
                lastSwitchEpochMs = newSettings.lastSwitchEpochMs
            }
            if (lastUnlockEpochMs == 0L && newSettings.lastUnlockTriggerEpochMs > 0L) {
                lastUnlockEpochMs = newSettings.lastUnlockTriggerEpochMs
            }

            settings = newSettings
            albums = newAlbums

            val availableMap = albums.associateBy { it.album.id }
            val nonEmptyIds = albums.filter { it.slides.isNotEmpty() }.map { it.album.id }.toSet()
            val resolvedAlbumId = ScheduleResolver.resolveEffectiveAlbumId(
                settings = settings,
                availableAlbumIds = nonEmptyIds.ifEmpty { availableMap.keys }
            )

            val resolvedSlides = resolvedAlbumId?.let { availableMap[it]?.orderedSlides }.orEmpty()
            val albumChanged = resolvedAlbumId != activeAlbumId
            activeAlbumId = resolvedAlbumId
            activeSlides = resolvedSlides

            if (activeSlides.isEmpty()) {
                currentBitmap = null
                previousBitmap = null
                if (isEngineVisible && isSurfaceReady) {
                    drawSingleFrame(1f)
                }
                return
            }

            if (albumChanged) {
                currentSlideIndex = settings.currentSlideIndex.coerceIn(0, activeSlides.lastIndex)
                loadSlideAndDisplay(
                    slide = activeSlides[currentSlideIndex],
                    animate = isEngineVisible && currentBitmap != null && !isBatteryConstrained(),
                    albumChanged = true
                )
            } else if (manualTriggered) {
                advanceToNextSlide(
                    animate = isEngineVisible && !isBatteryConstrained(),
                    isUnlockTrigger = false
                )
            } else {
                // Keep index valid if slides were deleted, and repaint visual settings (dimming/scrim)
                val existingIdx = activeSlides.indexOfFirst { it.id == currentSlideId }
                if (existingIdx >= 0) {
                    currentSlideIndex = existingIdx
                    if (isEngineVisible && isSurfaceReady && !isAnimating) {
                        drawSingleFrame(1f)
                    }
                } else {
                    currentSlideIndex = currentSlideIndex.coerceIn(0, activeSlides.lastIndex)
                    loadSlideAndDisplay(
                        slide = activeSlides[currentSlideIndex],
                        animate = false,
                        albumChanged = false
                    )
                }
            }
        }

        private fun handleUserUnlocked() {
            if (!settings.switchOnUnlock || activeSlides.size <= 1) return
            if (isBatteryConstrained() && !settings.instantSwapWhenLowBattery) return

            val now = System.currentTimeMillis()
            val cooldownMs = settings.unlockCooldownSec.coerceAtLeast(5) * 1000L
            if (now - lastUnlockEpochMs < cooldownMs) return

            lastUnlockEpochMs = now
            advanceToNextSlide(
                animate = isEngineVisible && !isBatteryConstrained(),
                isUnlockTrigger = true
            )
        }

        private fun checkScheduleOrIntervalSwitch(allowAnimation: Boolean): Boolean {
            if (albums.isEmpty()) return false

            val nonEmptyIds = albums.filter { it.slides.isNotEmpty() }.map { it.album.id }.toSet()
            val resolvedAlbumId = ScheduleResolver.resolveEffectiveAlbumId(
                settings = settings,
                availableAlbumIds = nonEmptyIds
            )
            if (resolvedAlbumId != null && resolvedAlbumId != activeAlbumId) {
                val targetAlbum = albums.firstOrNull { it.album.id == resolvedAlbumId }
                if (targetAlbum != null && targetAlbum.orderedSlides.isNotEmpty()) {
                    activeAlbumId = resolvedAlbumId
                    activeSlides = targetAlbum.orderedSlides
                    currentSlideIndex = 0
                    loadSlideAndDisplay(
                        slide = activeSlides[0],
                        animate = allowAnimation && !isBatteryConstrained(),
                        albumChanged = true
                    )
                    return true
                }
            }

            if (activeSlides.size <= 1) return false
            val intervalMin = settings.intervalMinutes
            if (intervalMin <= 0) return false
            if (isBatteryConstrained() && !settings.instantSwapWhenLowBattery) return false

            val now = System.currentTimeMillis()
            if (lastSwitchEpochMs == 0L) {
                lastSwitchEpochMs = now
                return false
            }

            val intervalMs = intervalMin * 60_000L
            if (now - lastSwitchEpochMs >= intervalMs) {
                advanceToNextSlide(
                    animate = allowAnimation && !isBatteryConstrained(),
                    isUnlockTrigger = false
                )
                return true
            }
            return false
        }

        private fun advanceToNextSlide(animate: Boolean, isUnlockTrigger: Boolean) {
            if (activeSlides.isEmpty()) return
            val nextIndex = if (activeSlides.size == 1) {
                0
            } else if (settings.shuffleEnabled) {
                var candidate = Random.nextInt(activeSlides.size)
                if (candidate == currentSlideIndex) {
                    candidate = (candidate + 1) % activeSlides.size
                }
                candidate
            } else {
                (currentSlideIndex + 1) % activeSlides.size
            }

            currentSlideIndex = nextIndex
            val now = System.currentTimeMillis()
            lastSwitchEpochMs = now

            engineScope.launch(Dispatchers.IO) {
                repository.settingsStore.recordSlideState(
                    slideIndex = nextIndex,
                    switchEpochMs = now,
                    unlockEpochMs = if (isUnlockTrigger) now else null
                )
            }

            loadSlideAndDisplay(
                slide = activeSlides[nextIndex],
                animate = animate,
                albumChanged = false
            )
        }

        private fun loadSlideAndDisplay(
            slide: SlideEntity,
            animate: Boolean,
            albumChanged: Boolean
        ) {
            decodeJob?.cancel()
            decodeJob = engineScope.launch {
                val targetW = if (surfaceWidth > 0) surfaceWidth else resources.displayMetrics.widthPixels
                val targetH = if (surfaceHeight > 0) surfaceHeight else resources.displayMetrics.heightPixels

                val decoded = withContext(Dispatchers.IO) {
                    repository.imageCache.decodeSlideBitmap(slide, targetW, targetH)
                } ?: return@launch

                currentSlideId = slide.id

                val shouldAnimate = animate &&
                    isEngineVisible &&
                    isSurfaceReady &&
                    currentBitmap != null &&
                    !isBatteryConstrained()

                if (shouldAnimate) {
                    val oldPrev = previousBitmap
                    previousBitmap = currentBitmap
                    currentBitmap = decoded
                    if (oldPrev != null && oldPrev !== previousBitmap && oldPrev !== currentBitmap) {
                        oldPrev.recycle()
                    }
                    startTransitionAnimation()
                } else {
                    stopChoreographer()
                    val oldPrev = previousBitmap
                    val oldCurr = currentBitmap
                    previousBitmap = null
                    currentBitmap = decoded
                    animProgress = 1f
                    isAnimating = false
                    if (oldPrev != null && oldPrev !== decoded) oldPrev.recycle()
                    if (oldCurr != null && oldCurr !== decoded && oldCurr !== oldPrev) oldCurr.recycle()
                    if (isSurfaceReady) {
                        drawSingleFrame(1f)
                    }
                }

                // Controlled Material You update: only when user enables it & album switched (or first load)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 &&
                    settings.materialYouSyncOnAlbumChange &&
                    (albumChanged || lastNotifiedColorsAlbumId == null)
                ) {
                    lastNotifiedColorsAlbumId = activeAlbumId
                    runCatching { notifyColorsChanged() }
                }
            }
        }

        private fun startTransitionAnimation() {
            stopChoreographer()
            animDurationMs = settings.transitionDurationMs.coerceIn(300, 2500).toLong()
            animStartUptimeMs = SystemClock.uptimeMillis()
            animProgress = 0f
            isAnimating = true
            Choreographer.getInstance().postFrameCallback(frameCallback)
        }

        private fun finishAnimationAndIdle() {
            stopChoreographer()
            isAnimating = false
            animProgress = 1f
            val oldPrev = previousBitmap
            previousBitmap = null
            if (isSurfaceReady) {
                drawSingleFrame(1f)
            }
            if (oldPrev != null && oldPrev !== currentBitmap) {
                oldPrev.recycle()
            }
        }

        private fun stopChoreographer() {
            Choreographer.getInstance().removeFrameCallback(frameCallback)
        }

        private fun drawSingleFrame(progress: Float) {
            if (!isSurfaceReady) return
            val holder = surfaceHolder ?: return
            val canvas = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    holder.lockHardwareCanvas()
                } else {
                    holder.lockCanvas()
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Hardware canvas unavailable, falling back to software canvas", t)
                runCatching { holder.lockCanvas() }.getOrNull()
            } ?: return

            try {
                val locked = keyguardManager?.isKeyguardLocked == true
                val dim = ScheduleResolver.effectiveDimAmount(
                    settings = settings,
                    isKeyguardLocked = locked,
                    hourOfDay = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                )
                renderer.drawFrame(
                    canvas = canvas,
                    width = canvas.width,
                    height = canvas.height,
                    previousBitmap = previousBitmap,
                    currentBitmap = currentBitmap,
                    rawProgress = progress,
                    transitionType = settings.transitionType,
                    xOffset = xOffset,
                    parallaxEnabled = settings.parallaxEnabled,
                    dimAmount = dim,
                    topBottomScrimEnabled = settings.topBottomScrimEnabled
                )
            } finally {
                runCatching { holder.unlockCanvasAndPost(canvas) }
            }
        }

        private fun isBatteryConstrained(): Boolean {
            if (settings.pauseOnPowerSaveMode && powerManager?.isPowerSaveMode == true) {
                return true
            }
            val batteryIntent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            if (!isCharging && level >= 0 && scale > 0) {
                val pct = (level * 100) / scale
                if (pct <= settings.lowBatteryThresholdPercent) {
                    return true
                }
            }
            return false
        }

        private fun recycleBitmaps() {
            val prev = previousBitmap
            val curr = currentBitmap
            previousBitmap = null
            currentBitmap = null
            if (prev != null && !prev.isRecycled) prev.recycle()
            if (curr != null && curr !== prev && !curr.isRecycled) curr.recycle()
        }
    }

    companion object {
        private const val TAG = "LumaWallpaperService"
    }
}
