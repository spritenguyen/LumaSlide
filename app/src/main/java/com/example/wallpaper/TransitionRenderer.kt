package com.example.wallpaper

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import com.example.data.model.TransitionType
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

class TransitionRenderer {

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val topScrimPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bottomScrimPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val drawMatrix = Matrix()

    private var cachedScrimWidth = -1
    private var cachedScrimHeight = -1

    fun drawFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        previousBitmap: Bitmap?,
        currentBitmap: Bitmap?,
        rawProgress: Float,
        transitionType: TransitionType,
        xOffset: Float,
        parallaxEnabled: Boolean,
        dimAmount: Float,
        topBottomScrimEnabled: Boolean
    ) {
        if (width <= 0 || height <= 0) return

        // Base AMOLED deep obsidian fill
        canvas.drawColor(Color.rgb(9, 12, 18))

        val t = easeInOutCubic(rawProgress.coerceIn(0f, 1f))
        val effectiveOffset = if (parallaxEnabled) xOffset.coerceIn(0f, 1f) else 0.5f

        if (currentBitmap == null && previousBitmap == null) {
            return
        }

        if (previousBitmap == null || rawProgress >= 1f || previousBitmap === currentBitmap) {
            currentBitmap?.let { bmp ->
                drawCenterCropBitmap(
                    canvas = canvas,
                    bitmap = bmp,
                    surfaceW = width,
                    surfaceH = height,
                    xOffset = effectiveOffset,
                    parallaxEnabled = parallaxEnabled,
                    extraScale = 1f,
                    translateX = 0f,
                    alpha = 255
                )
            }
        } else if (currentBitmap != null) {
            when (transitionType) {
                TransitionType.CROSSFADE -> {
                    drawCenterCropBitmap(
                        canvas, previousBitmap, width, height,
                        effectiveOffset, parallaxEnabled, 1f, 0f, 255
                    )
                    drawCenterCropBitmap(
                        canvas, currentBitmap, width, height,
                        effectiveOffset, parallaxEnabled, 1f, 0f, (t * 255f).toInt().coerceIn(0, 255)
                    )
                }

                TransitionType.SLIDE_PUSH -> {
                    val outgoingShift = -width * 0.28f * t
                    val incomingShift = width * (1f - t)
                    drawCenterCropBitmap(
                        canvas, previousBitmap, width, height,
                        effectiveOffset, parallaxEnabled, 1f, outgoingShift, 255
                    )
                    // Subtle depth shadow over receding outgoing slide
                    val shadowAlpha = (t * 95f).toInt().coerceIn(0, 95)
                    if (shadowAlpha > 0) {
                        overlayPaint.color = Color.argb(shadowAlpha, 0, 0, 0)
                        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), overlayPaint)
                    }
                    drawCenterCropBitmap(
                        canvas, currentBitmap, width, height,
                        effectiveOffset, parallaxEnabled, 1f, incomingShift, 255
                    )
                }

                TransitionType.ZOOM_FADE -> {
                    val outScale = 1f - (0.04f * t)
                    val inScale = 1.07f - (0.07f * t)
                    drawCenterCropBitmap(
                        canvas, previousBitmap, width, height,
                        effectiveOffset, parallaxEnabled, outScale, 0f, 255
                    )
                    drawCenterCropBitmap(
                        canvas, currentBitmap, width, height,
                        effectiveOffset, parallaxEnabled, inScale, 0f, (t * 255f).toInt().coerceIn(0, 255)
                    )
                }

                TransitionType.SOFT_BLUR -> {
                    val outScale = 1f + (0.03f * t)
                    val inScale = 1.03f - (0.03f * t)
                    drawCenterCropBitmap(
                        canvas, previousBitmap, width, height,
                        effectiveOffset, parallaxEnabled, outScale, 0f, 255
                    )
                    drawCenterCropBitmap(
                        canvas, currentBitmap, width, height,
                        effectiveOffset, parallaxEnabled, inScale, 0f, (t * 255f).toInt().coerceIn(0, 255)
                    )
                    // Gentle translucent glass-mist bloom peaking smoothly mid-transition
                    val mistWave = sin(t * PI).toFloat().coerceIn(0f, 1f)
                    val mistAlpha = (mistWave * 52f).toInt().coerceIn(0, 52)
                    if (mistAlpha > 0) {
                        overlayPaint.color = Color.argb(mistAlpha, 18, 24, 38)
                        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), overlayPaint)
                    }
                }
            }
        }

        // One UI 6.1 readability dimming layer
        val safeDim = dimAmount.coerceIn(0f, 0.75f)
        if (safeDim > 0.005f) {
            overlayPaint.color = Color.argb((safeDim * 255f).toInt().coerceIn(0, 200), 0, 0, 0)
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), overlayPaint)
        }

        // Subtle top (status/lock clock) & bottom (dock/icon label) scrims
        if (topBottomScrimEnabled) {
            ensureScrimShaders(width, height)
            canvas.drawRect(0f, 0f, width.toFloat(), height * 0.28f, topScrimPaint)
            canvas.drawRect(0f, height * 0.78f, width.toFloat(), height.toFloat(), bottomScrimPaint)
        }
    }

    private fun drawCenterCropBitmap(
        canvas: Canvas,
        bitmap: Bitmap,
        surfaceW: Int,
        surfaceH: Int,
        xOffset: Float,
        parallaxEnabled: Boolean,
        extraScale: Float,
        translateX: Float,
        alpha: Int
    ) {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return

        val parallaxHeadroom = if (parallaxEnabled) 1.07f else 1f
        val baseScale = max(
            surfaceW.toFloat() / bitmap.width.toFloat(),
            surfaceH.toFloat() / bitmap.height.toFloat()
        )
        val scale = baseScale * parallaxHeadroom * extraScale

        val scaledW = bitmap.width * scale
        val scaledH = bitmap.height * scale
        val excessX = (scaledW - surfaceW).coerceAtLeast(0f)
        val offsetRatio = if (parallaxEnabled) xOffset else 0.5f

        val dx = -excessX * offsetRatio + translateX
        val dy = (surfaceH - scaledH) * 0.5f

        drawMatrix.reset()
        drawMatrix.setScale(scale, scale)
        drawMatrix.postTranslate(dx, dy)

        bitmapPaint.alpha = alpha
        canvas.drawBitmap(bitmap, drawMatrix, bitmapPaint)
    }

    private fun ensureScrimShaders(width: Int, height: Int) {
        if (cachedScrimWidth == width && cachedScrimHeight == height) return
        cachedScrimWidth = width
        cachedScrimHeight = height

        topScrimPaint.shader = LinearGradient(
            0f,
            0f,
            0f,
            height * 0.28f,
            Color.argb(95, 0, 0, 0),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        bottomScrimPaint.shader = LinearGradient(
            0f,
            height * 0.78f,
            0f,
            height.toFloat(),
            Color.TRANSPARENT,
            Color.argb(115, 0, 0, 0),
            Shader.TileMode.CLAMP
        )
    }

    companion object {
        fun easeInOutCubic(x: Float): Float {
            return if (x < 0.5f) {
                4f * x * x * x
            } else {
                val f = -2f * x + 2f
                1f - (f * f * f) / 2f
            }
        }
    }
}
