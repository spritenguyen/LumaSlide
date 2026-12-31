package com.example.data

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.data.image.ImageOptimizerCache
import com.example.data.local.AlbumEntity
import com.example.data.local.AlbumWithSlides
import com.example.data.local.LumaDao
import com.example.data.local.SlideEntity
import com.example.data.local.SettingsDataStore
import com.example.data.model.BundledAssets
import com.example.data.model.WallpaperSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class ImportBatchResult(
    val importedCount: Int,
    val failedCount: Int
)

class WallpaperRepository(
    private val context: Context,
    private val dao: LumaDao,
    val settingsStore: SettingsDataStore,
    val imageCache: ImageOptimizerCache
) {
    private val seedMutex = Mutex()

    val albumsFlow: Flow<List<AlbumWithSlides>> = dao.observeAlbumsWithSlides()
    val settingsFlow: Flow<WallpaperSettings> = settingsStore.settingsFlow

    fun observeAlbum(albumId: Long): Flow<AlbumWithSlides?> = dao.observeAlbumWithSlides(albumId)

    suspend fun ensureStarterContentSeeded() = seedMutex.withLock {
        if (dao.countAlbums() > 0) return@withLock

        val now = System.currentTimeMillis()
        val dayAlbumId = dao.insertAlbum(
            AlbumEntity(
                name = context.getString(R.string.albums_default_day_name),
                createdAt = now,
                isDefault = true
            )
        )
        val nightAlbumId = dao.insertAlbum(
            AlbumEntity(
                name = context.getString(R.string.albums_default_night_name),
                createdAt = now + 1,
                isDefault = true
            )
        )

        dao.insertSlides(
            listOf(
                SlideEntity(
                    albumId = dayAlbumId,
                    source = BundledAssets.KEY_DAY_PEAKS,
                    isBundledDrawable = true,
                    sortOrder = 0,
                    addedAt = now
                ),
                SlideEntity(
                    albumId = dayAlbumId,
                    source = BundledAssets.KEY_DAY_COAST,
                    isBundledDrawable = true,
                    sortOrder = 1,
                    addedAt = now + 1
                ),
                SlideEntity(
                    albumId = nightAlbumId,
                    source = BundledAssets.KEY_NIGHT_AURORA,
                    isBundledDrawable = true,
                    sortOrder = 0,
                    addedAt = now + 2
                ),
                SlideEntity(
                    albumId = nightAlbumId,
                    source = BundledAssets.KEY_NIGHT_DUNES,
                    isBundledDrawable = true,
                    sortOrder = 1,
                    addedAt = now + 3
                )
            )
        )

        settingsStore.update { current ->
            current.copy(
                activeAlbumId = if (current.activeAlbumId <= 0L) dayAlbumId else current.activeAlbumId,
                dayAlbumId = if (current.dayAlbumId <= 0L) dayAlbumId else current.dayAlbumId,
                nightAlbumId = if (current.nightAlbumId <= 0L) nightAlbumId else current.nightAlbumId
            )
        }
    }

    suspend fun getAllAlbumsSync(): List<AlbumWithSlides> = dao.getAllAlbumsWithSlidesSync()

    suspend fun createAlbum(name: String): Long {
        val trimmed = name.trim()
        val newId = dao.insertAlbum(AlbumEntity(name = trimmed))
        val settings = settingsStore.currentSettings()
        if (settings.activeAlbumId <= 0L) {
            settingsStore.update { it.copy(activeAlbumId = newId) }
        }
        return newId
    }

    suspend fun renameAlbum(albumId: Long, newName: String) {
        dao.renameAlbum(albumId, newName.trim())
    }

    suspend fun deleteAlbum(albumId: Long) = withContext(Dispatchers.IO) {
        val slides = dao.getSlidesForAlbumSync(albumId)
        slides.forEach { imageCache.deleteCachedFile(it) }
        dao.deleteAlbumById(albumId)

        val remaining = dao.getAllAlbumsWithSlidesSync()
        val fallbackId = remaining.firstOrNull()?.album?.id ?: -1L
        settingsStore.update { current ->
            current.copy(
                activeAlbumId = if (current.activeAlbumId == albumId) fallbackId else current.activeAlbumId,
                dayAlbumId = if (current.dayAlbumId == albumId) fallbackId else current.dayAlbumId,
                nightAlbumId = if (current.nightAlbumId == albumId) fallbackId else current.nightAlbumId
            )
        }
    }

    suspend fun deleteSlide(slideId: Long) = withContext(Dispatchers.IO) {
        val slide = dao.getSlideById(slideId) ?: return@withContext
        imageCache.deleteCachedFile(slide)
        dao.deleteSlideById(slideId)
    }

    suspend fun importPhotosIntoAlbum(
        albumId: Long,
        uris: List<Uri>,
        onProgress: (completed: Int, total: Int) -> Unit
    ): ImportBatchResult = withContext(Dispatchers.IO) {
        var nextOrder = dao.getMaxSortOrder(albumId) + 1
        var imported = 0
        var failed = 0
        val newSlides = mutableListOf<SlideEntity>()

        uris.forEachIndexed { idx, uri ->
            val result = imageCache.importAndOptimize(uri)
            if (result != null) {
                newSlides += SlideEntity(
                    albumId = albumId,
                    source = result.filePath,
                    isBundledDrawable = false,
                    sortOrder = nextOrder++,
                    addedAt = System.currentTimeMillis(),
                    width = result.width,
                    height = result.height
                )
                imported++
            } else {
                failed++
            }
            onProgress(idx + 1, uris.size)
        }

        if (newSlides.isNotEmpty()) {
            dao.insertSlides(newSlides)
        }

        ImportBatchResult(importedCount = imported, failedCount = failed)
    }

    suspend fun updateSettings(transform: (WallpaperSettings) -> WallpaperSettings) {
        settingsStore.update(transform)
    }

    suspend fun triggerNextSlideNow() {
        settingsStore.triggerNextSlideNow()
    }
}
