package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.TransitionType
import com.example.data.model.WallpaperSettings
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.lumaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "luma_slide_preferences"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val ACTIVE_ALBUM_ID = longPreferencesKey("active_album_id")
        val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val CURRENT_SLIDE_INDEX = intPreferencesKey("current_slide_index")
        val LAST_SWITCH_EPOCH_MS = longPreferencesKey("last_switch_epoch_ms")
        val LAST_UNLOCK_TRIGGER_EPOCH_MS = longPreferencesKey("last_unlock_trigger_epoch_ms")
        val MANUAL_TRIGGER_NONCE = longPreferencesKey("manual_trigger_nonce")
        val TRANSITION_TYPE = stringPreferencesKey("transition_type")
        val TRANSITION_DURATION_MS = intPreferencesKey("transition_duration_ms")
        val PARALLAX_ENABLED = booleanPreferencesKey("parallax_enabled")
        val DIM_AMOUNT = floatPreferencesKey("dim_amount")
        val TOP_BOTTOM_SCRIM = booleanPreferencesKey("top_bottom_scrim")
        val LOCK_EXTRA_DIM = booleanPreferencesKey("lock_extra_dim")
        val MATERIAL_YOU_SYNC = booleanPreferencesKey("material_you_sync")
        val INTERVAL_MINUTES = intPreferencesKey("interval_minutes")
        val SWITCH_ON_UNLOCK = booleanPreferencesKey("switch_on_unlock")
        val UNLOCK_COOLDOWN_SEC = intPreferencesKey("unlock_cooldown_sec")
        val DAY_NIGHT_ENABLED = booleanPreferencesKey("day_night_enabled")
        val DAY_START_HOUR = intPreferencesKey("day_start_hour")
        val NIGHT_START_HOUR = intPreferencesKey("night_start_hour")
        val DAY_ALBUM_ID = longPreferencesKey("day_album_id")
        val NIGHT_ALBUM_ID = longPreferencesKey("night_album_id")
        val NIGHT_EXTRA_DIM = floatPreferencesKey("night_extra_dim")
        val PAUSE_ON_POWER_SAVE = booleanPreferencesKey("pause_on_power_save")
        val LOW_BATTERY_THRESHOLD = intPreferencesKey("low_battery_threshold")
        val INSTANT_SWAP_LOW_BATTERY = booleanPreferencesKey("instant_swap_low_battery")
    }

    val settingsFlow: Flow<WallpaperSettings> = context.lumaDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs -> mapPreferences(prefs) }

    suspend fun currentSettings(): WallpaperSettings = settingsFlow.first()

    suspend fun update(transform: (WallpaperSettings) -> WallpaperSettings) {
        context.lumaDataStore.edit { prefs ->
            val current = mapPreferences(prefs)
            val updated = transform(current)
            writePreferences(prefs, updated)
        }
    }

    suspend fun triggerNextSlideNow() {
        context.lumaDataStore.edit { prefs ->
            val currentNonce = prefs[Keys.MANUAL_TRIGGER_NONCE] ?: 0L
            prefs[Keys.MANUAL_TRIGGER_NONCE] = currentNonce + 1L
        }
    }

    suspend fun recordSlideState(
        slideIndex: Int,
        switchEpochMs: Long,
        unlockEpochMs: Long? = null
    ) {
        context.lumaDataStore.edit { prefs ->
            prefs[Keys.CURRENT_SLIDE_INDEX] = slideIndex
            prefs[Keys.LAST_SWITCH_EPOCH_MS] = switchEpochMs
            if (unlockEpochMs != null) {
                prefs[Keys.LAST_UNLOCK_TRIGGER_EPOCH_MS] = unlockEpochMs
            }
        }
    }

    private fun mapPreferences(prefs: Preferences): WallpaperSettings {
        val defaults = WallpaperSettings()
        return WallpaperSettings(
            activeAlbumId = prefs[Keys.ACTIVE_ALBUM_ID] ?: defaults.activeAlbumId,
            shuffleEnabled = prefs[Keys.SHUFFLE_ENABLED] ?: defaults.shuffleEnabled,
            currentSlideIndex = prefs[Keys.CURRENT_SLIDE_INDEX] ?: defaults.currentSlideIndex,
            lastSwitchEpochMs = prefs[Keys.LAST_SWITCH_EPOCH_MS] ?: defaults.lastSwitchEpochMs,
            lastUnlockTriggerEpochMs = prefs[Keys.LAST_UNLOCK_TRIGGER_EPOCH_MS] ?: defaults.lastUnlockTriggerEpochMs,
            manualTriggerNonce = prefs[Keys.MANUAL_TRIGGER_NONCE] ?: defaults.manualTriggerNonce,
            transitionType = TransitionType.fromKey(prefs[Keys.TRANSITION_TYPE]),
            transitionDurationMs = prefs[Keys.TRANSITION_DURATION_MS] ?: defaults.transitionDurationMs,
            parallaxEnabled = prefs[Keys.PARALLAX_ENABLED] ?: defaults.parallaxEnabled,
            dimAmount = prefs[Keys.DIM_AMOUNT] ?: defaults.dimAmount,
            topBottomScrimEnabled = prefs[Keys.TOP_BOTTOM_SCRIM] ?: defaults.topBottomScrimEnabled,
            lockScreenExtraDimEnabled = prefs[Keys.LOCK_EXTRA_DIM] ?: defaults.lockScreenExtraDimEnabled,
            materialYouSyncOnAlbumChange = prefs[Keys.MATERIAL_YOU_SYNC] ?: defaults.materialYouSyncOnAlbumChange,
            intervalMinutes = prefs[Keys.INTERVAL_MINUTES] ?: defaults.intervalMinutes,
            switchOnUnlock = prefs[Keys.SWITCH_ON_UNLOCK] ?: defaults.switchOnUnlock,
            unlockCooldownSec = prefs[Keys.UNLOCK_COOLDOWN_SEC] ?: defaults.unlockCooldownSec,
            dayNightScheduleEnabled = prefs[Keys.DAY_NIGHT_ENABLED] ?: defaults.dayNightScheduleEnabled,
            dayStartHour = prefs[Keys.DAY_START_HOUR] ?: defaults.dayStartHour,
            nightStartHour = prefs[Keys.NIGHT_START_HOUR] ?: defaults.nightStartHour,
            dayAlbumId = prefs[Keys.DAY_ALBUM_ID] ?: defaults.dayAlbumId,
            nightAlbumId = prefs[Keys.NIGHT_ALBUM_ID] ?: defaults.nightAlbumId,
            nightExtraDimAmount = prefs[Keys.NIGHT_EXTRA_DIM] ?: defaults.nightExtraDimAmount,
            pauseOnPowerSaveMode = prefs[Keys.PAUSE_ON_POWER_SAVE] ?: defaults.pauseOnPowerSaveMode,
            lowBatteryThresholdPercent = prefs[Keys.LOW_BATTERY_THRESHOLD] ?: defaults.lowBatteryThresholdPercent,
            instantSwapWhenLowBattery = prefs[Keys.INSTANT_SWAP_LOW_BATTERY] ?: defaults.instantSwapWhenLowBattery
        )
    }

    private fun writePreferences(prefs: MutablePreferences, s: WallpaperSettings) {
        prefs[Keys.ACTIVE_ALBUM_ID] = s.activeAlbumId
        prefs[Keys.SHUFFLE_ENABLED] = s.shuffleEnabled
        prefs[Keys.CURRENT_SLIDE_INDEX] = s.currentSlideIndex
        prefs[Keys.LAST_SWITCH_EPOCH_MS] = s.lastSwitchEpochMs
        prefs[Keys.LAST_UNLOCK_TRIGGER_EPOCH_MS] = s.lastUnlockTriggerEpochMs
        prefs[Keys.MANUAL_TRIGGER_NONCE] = s.manualTriggerNonce
        prefs[Keys.TRANSITION_TYPE] = s.transitionType.storageKey
        prefs[Keys.TRANSITION_DURATION_MS] = s.transitionDurationMs
        prefs[Keys.PARALLAX_ENABLED] = s.parallaxEnabled
        prefs[Keys.DIM_AMOUNT] = s.dimAmount
        prefs[Keys.TOP_BOTTOM_SCRIM] = s.topBottomScrimEnabled
        prefs[Keys.LOCK_EXTRA_DIM] = s.lockScreenExtraDimEnabled
        prefs[Keys.MATERIAL_YOU_SYNC] = s.materialYouSyncOnAlbumChange
        prefs[Keys.INTERVAL_MINUTES] = s.intervalMinutes
        prefs[Keys.SWITCH_ON_UNLOCK] = s.switchOnUnlock
        prefs[Keys.UNLOCK_COOLDOWN_SEC] = s.unlockCooldownSec
        prefs[Keys.DAY_NIGHT_ENABLED] = s.dayNightScheduleEnabled
        prefs[Keys.DAY_START_HOUR] = s.dayStartHour
        prefs[Keys.NIGHT_START_HOUR] = s.nightStartHour
        prefs[Keys.DAY_ALBUM_ID] = s.dayAlbumId
        prefs[Keys.NIGHT_ALBUM_ID] = s.nightAlbumId
        prefs[Keys.NIGHT_EXTRA_DIM] = s.nightExtraDimAmount
        prefs[Keys.PAUSE_ON_POWER_SAVE] = s.pauseOnPowerSaveMode
        prefs[Keys.LOW_BATTERY_THRESHOLD] = s.lowBatteryThresholdPercent
        prefs[Keys.INSTANT_SWAP_LOW_BATTERY] = s.instantSwapWhenLowBattery
    }
}
