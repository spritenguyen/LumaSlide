package com.example.wallpaper

import android.app.StatusBarManager
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.drawable.Icon
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import com.example.R

data class DevicePowerStatus(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val isPowerSaveMode: Boolean
)

object WallpaperSystemHelper {

    fun isLumaWallpaperActive(context: Context): Boolean {
        val info = runCatching { WallpaperManager.getInstance(context).wallpaperInfo }.getOrNull()
        return info?.packageName == context.packageName &&
            info.serviceName == LumaWallpaperService::class.java.name
    }

    fun buildLiveWallpaperIntent(context: Context): Intent {
        val direct = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(context, LumaWallpaperService::class.java)
            )
        }
        return if (direct.resolveActivity(context.packageManager) != null) {
            direct
        } else {
            Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)
        }
    }

    fun readDevicePowerStatus(context: Context): DevicePowerStatus {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isPowerSave = powerManager?.isPowerSaveMode == true

        val intent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pct = if (level >= 0 && scale > 0) ((level * 100) / scale).coerceIn(0, 100) else 100
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        return DevicePowerStatus(
            batteryPercent = pct,
            isCharging = charging,
            isPowerSaveMode = isPowerSave
        )
    }

    fun requestAddQuickSettingsTile(
        context: Context,
        onSupportedRequested: () -> Unit,
        onFallbackManualHint: () -> Unit
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val statusBarManager = context.getSystemService(StatusBarManager::class.java)
            if (statusBarManager != null) {
                runCatching {
                    statusBarManager.requestAddTileService(
                        ComponentName(context, NextSlideTileService::class.java),
                        context.getString(R.string.qs_tile_label),
                        Icon.createWithResource(context, R.drawable.ic_qs_next_slide),
                        context.mainExecutor
                    ) {
                        onSupportedRequested()
                    }
                    return
                }
            }
        }
        onFallbackManualHint()
    }
}
