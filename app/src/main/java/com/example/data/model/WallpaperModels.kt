package com.example.data.model

import androidx.annotation.DrawableRes
import com.example.R
import java.util.Calendar

enum class TransitionType(val storageKey: String) {
    CROSSFADE("crossfade"),
    SLIDE_PUSH("slide_push"),
    ZOOM_FADE("zoom_fade"),
    SOFT_BLUR("soft_blur");

    companion object {
        fun fromKey(key: String?): TransitionType =
            entries.firstOrNull { it.storageKey == key } ?: CROSSFADE
    }
}

enum class SchedulePeriod {
    DAY,
    NIGHT
}

data class WallpaperSettings(
    val activeAlbumId: Long = -1L,
    val shuffleEnabled: Boolean = false,
    val currentSlideIndex: Int = 0,
    val lastSwitchEpochMs: Long = 0L,
    val lastUnlockTriggerEpochMs: Long = 0L,
    val manualTriggerNonce: Long = 0L,
    val transitionType: TransitionType = TransitionType.CROSSFADE,
    val transitionDurationMs: Int = 950,
    val parallaxEnabled: Boolean = true,
    val dimAmount: Float = 0.12f,
    val topBottomScrimEnabled: Boolean = true,
    val lockScreenExtraDimEnabled: Boolean = true,
    val materialYouSyncOnAlbumChange: Boolean = false,
    val intervalMinutes: Int = 30,
    val switchOnUnlock: Boolean = true,
    val unlockCooldownSec: Int = 60,
    val dayNightScheduleEnabled: Boolean = true,
    val dayStartHour: Int = 6,
    val nightStartHour: Int = 18,
    val dayAlbumId: Long = -1L,
    val nightAlbumId: Long = -1L,
    val nightExtraDimAmount: Float = 0.14f,
    val pauseOnPowerSaveMode: Boolean = true,
    val lowBatteryThresholdPercent: Int = 20,
    val instantSwapWhenLowBattery: Boolean = true
)

object BundledAssets {
    const val KEY_DAY_PEAKS = "bundled_day_peaks"
    const val KEY_DAY_COAST = "bundled_day_coast"
    const val KEY_NIGHT_AURORA = "bundled_night_aurora"
    const val KEY_NIGHT_DUNES = "bundled_night_dunes"

    @DrawableRes
    fun drawableResForKey(key: String): Int = when (key) {
        KEY_DAY_PEAKS -> R.drawable.img_slide_day_peaks_1798654152416
        KEY_DAY_COAST -> R.drawable.img_slide_day_coast_1798654153915
        KEY_NIGHT_AURORA -> R.drawable.img_slide_night_aurora_1798654154400
        KEY_NIGHT_DUNES -> R.drawable.img_slide_night_dunes_1798654153498
        else -> R.drawable.img_slide_day_peaks_1798654152416
    }
}

object ScheduleResolver {
    fun currentPeriod(
        settings: WallpaperSettings,
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): SchedulePeriod {
        val dayStart = settings.dayStartHour.coerceIn(0, 23)
        val nightStart = settings.nightStartHour.coerceIn(0, 23)
        val isDay = if (dayStart < nightStart) {
            hourOfDay in dayStart until nightStart
        } else if (dayStart > nightStart) {
            hourOfDay >= dayStart || hourOfDay < nightStart
        } else {
            true
        }
        return if (isDay) SchedulePeriod.DAY else SchedulePeriod.NIGHT
    }

    fun resolveEffectiveAlbumId(
        settings: WallpaperSettings,
        availableAlbumIds: Set<Long>,
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): Long? {
        if (availableAlbumIds.isEmpty()) return null
        if (settings.dayNightScheduleEnabled) {
            val scheduledId = when (currentPeriod(settings, hourOfDay)) {
                SchedulePeriod.DAY -> settings.dayAlbumId
                SchedulePeriod.NIGHT -> settings.nightAlbumId
            }
            if (scheduledId in availableAlbumIds) {
                return scheduledId
            }
        }
        if (settings.activeAlbumId in availableAlbumIds) {
            return settings.activeAlbumId
        }
        return availableAlbumIds.firstOrNull()
    }

    fun effectiveDimAmount(
        settings: WallpaperSettings,
        isKeyguardLocked: Boolean,
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): Float {
        var dim = settings.dimAmount.coerceIn(0f, 0.6f)
        if (settings.dayNightScheduleEnabled && currentPeriod(settings, hourOfDay) == SchedulePeriod.NIGHT) {
            dim += settings.nightExtraDimAmount.coerceIn(0f, 0.3f)
        }
        if (isKeyguardLocked && settings.lockScreenExtraDimEnabled) {
            dim += 0.12f
        }
        return dim.coerceIn(0f, 0.72f)
    }
}
