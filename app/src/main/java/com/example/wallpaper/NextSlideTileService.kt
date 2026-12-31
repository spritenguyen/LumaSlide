package com.example.wallpaper

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.LumaSlideApp
import com.example.R
import com.example.data.model.ScheduleResolver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class NextSlideTileService : TileService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        refreshTileState()
    }

    override fun onClick() {
        super.onClick()
        val app = application as? LumaSlideApp ?: return
        serviceScope.launch {
            app.container.repository.triggerNextSlideNow()
            qsTile?.let { tile ->
                tile.state = Tile.STATE_ACTIVE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    tile.subtitle = getString(R.string.qs_tile_subtitle_idle)
                }
                tile.updateTile()
            }
            refreshTileState()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun refreshTileState() {
        val tile = qsTile ?: return
        val app = application as? LumaSlideApp ?: return
        serviceScope.launch {
            val repo = app.container.repository
            repo.ensureStarterContentSeeded()
            val settings = repo.settingsStore.currentSettings()
            val albums = repo.getAllAlbumsSync()
            val activeId = ScheduleResolver.resolveEffectiveAlbumId(
                settings = settings,
                availableAlbumIds = albums.map { it.album.id }.toSet()
            )
            val activeAlbumName = albums.firstOrNull { it.album.id == activeId }?.album?.name
                ?: getString(R.string.qs_tile_subtitle_idle)

            tile.label = getString(R.string.qs_tile_label)
            tile.state = if (WallpaperSystemHelper.isLumaWallpaperActive(this@NextSlideTileService)) {
                Tile.STATE_ACTIVE
            } else {
                Tile.STATE_INACTIVE
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = activeAlbumName
            }
            tile.updateTile()
        }
    }
}
