package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.LumaSlideApp
import com.example.R
import com.example.data.WallpaperRepository
import com.example.data.local.AlbumWithSlides
import com.example.data.local.SlideEntity
import com.example.data.model.SchedulePeriod
import com.example.data.model.ScheduleResolver
import com.example.data.model.TransitionType
import com.example.data.model.WallpaperSettings
import com.example.wallpaper.DevicePowerStatus
import com.example.wallpaper.WallpaperSystemHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ImportProgressState(
    val completed: Int,
    val total: Int
)

data class MainUiState(
    val isLoading: Boolean = true,
    val albums: List<AlbumWithSlides> = emptyList(),
    val settings: WallpaperSettings = WallpaperSettings(),
    val isLiveWallpaperActive: Boolean = false,
    val devicePowerStatus: DevicePowerStatus = DevicePowerStatus(100, false, false),
    val previewLockScreenMode: Boolean = true,
    val previewSlideIndex: Int = 0,
    val importProgress: ImportProgressState? = null,
    val snackbarMessage: String? = null
) {
    val effectiveAlbum: AlbumWithSlides?
        get() {
            val nonEmptyIds = albums.filter { it.slides.isNotEmpty() }.map { it.album.id }.toSet()
            val resolvedId = ScheduleResolver.resolveEffectiveAlbumId(
                settings = settings,
                availableAlbumIds = nonEmptyIds.ifEmpty { albums.map { it.album.id }.toSet() }
            )
            return albums.firstOrNull { it.album.id == resolvedId } ?: albums.firstOrNull()
        }

    val effectiveSlides: List<SlideEntity>
        get() = effectiveAlbum?.orderedSlides.orEmpty()

    val currentPreviewSlide: SlideEntity?
        get() = effectiveSlides.getOrNull(previewSlideIndex.coerceIn(0, (effectiveSlides.size - 1).coerceAtLeast(0)))

    val currentSchedulePeriod: SchedulePeriod
        get() = ScheduleResolver.currentPeriod(settings)

    val isBatteryGuardActive: Boolean
        get() {
            if (settings.pauseOnPowerSaveMode && devicePowerStatus.isPowerSaveMode) return true
            if (!devicePowerStatus.isCharging && devicePowerStatus.batteryPercent <= settings.lowBatteryThresholdPercent) {
                return true
            }
            return false
        }
}

class MainViewModel(
    private val app: Application,
    private val repository: WallpaperRepository
) : AndroidViewModel(app) {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        refreshSystemStatus()
        viewModelScope.launch {
            repository.ensureStarterContentSeeded()
            combine(repository.albumsFlow, repository.settingsFlow) { albums, settings ->
                albums to settings
            }.collect { (albums, settings) ->
                _uiState.update { current ->
                    val nonEmptyIds = albums.filter { it.slides.isNotEmpty() }.map { it.album.id }.toSet()
                    val resolvedId = ScheduleResolver.resolveEffectiveAlbumId(
                        settings = settings,
                        availableAlbumIds = nonEmptyIds.ifEmpty { albums.map { it.album.id }.toSet() }
                    )
                    val slides = albums.firstOrNull { it.album.id == resolvedId }?.orderedSlides.orEmpty()
                    val clampedIdx = if (slides.isEmpty()) 0 else current.previewSlideIndex.coerceIn(0, slides.lastIndex)
                    current.copy(
                        isLoading = false,
                        albums = albums,
                        settings = settings,
                        previewSlideIndex = clampedIdx
                    )
                }
            }
        }
    }

    fun refreshSystemStatus() {
        val active = WallpaperSystemHelper.isLumaWallpaperActive(app)
        val power = WallpaperSystemHelper.readDevicePowerStatus(app)
        _uiState.update {
            it.copy(
                isLiveWallpaperActive = active,
                devicePowerStatus = power
            )
        }
    }

    fun setPreviewMode(isLockScreen: Boolean) {
        _uiState.update { it.copy(previewLockScreenMode = isLockScreen) }
    }

    fun triggerNextSlidePreviewAndEngine() {
        val slides = _uiState.value.effectiveSlides
        if (slides.isNotEmpty()) {
            val nextIdx = (_uiState.value.previewSlideIndex + 1) % slides.size
            _uiState.update { it.copy(previewSlideIndex = nextIdx) }
        }
        viewModelScope.launch {
            repository.triggerNextSlideNow()
        }
    }

    fun createAlbum(name: String, onCreated: (Long) -> Unit = {}) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val id = repository.createAlbum(trimmed)
            onCreated(id)
        }
    }

    fun renameAlbum(albumId: Long, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.renameAlbum(albumId, trimmed)
        }
    }

    fun deleteAlbum(albumId: Long) {
        viewModelScope.launch {
            repository.deleteAlbum(albumId)
        }
    }

    fun deleteSlide(slideId: Long) {
        viewModelScope.launch {
            repository.deleteSlide(slideId)
        }
    }

    fun importPhotos(albumId: Long, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(importProgress = ImportProgressState(0, uris.size)) }
            val result = repository.importPhotosIntoAlbum(albumId, uris) { done, total ->
                _uiState.update { it.copy(importProgress = ImportProgressState(done, total)) }
            }
            val msg = if (result.failedCount > 0) {
                app.getString(R.string.albums_import_partial_error, result.importedCount, result.failedCount)
            } else {
                app.getString(R.string.albums_import_done, result.importedCount)
            }
            _uiState.update {
                it.copy(
                    importProgress = null,
                    snackbarMessage = msg
                )
            }
        }
    }

    fun setActiveAlbum(albumId: Long) {
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(
                    activeAlbumId = albumId,
                    dayNightScheduleEnabled = false,
                    currentSlideIndex = 0
                )
            }
            _uiState.update { it.copy(previewSlideIndex = 0) }
        }
    }

    fun setDayAlbum(albumId: Long) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(dayAlbumId = albumId) }
        }
    }

    fun setNightAlbum(albumId: Long) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(nightAlbumId = albumId) }
        }
    }

    fun updateTransitionType(type: TransitionType) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(transitionType = type) }
        }
        // Automatically animate preview so user feels the chosen transition immediately
        val slides = _uiState.value.effectiveSlides
        if (slides.size > 1) {
            _uiState.update { it.copy(previewSlideIndex = (it.previewSlideIndex + 1) % slides.size) }
        }
    }

    fun updateTransitionDuration(ms: Int) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(transitionDurationMs = ms.coerceIn(400, 2000)) }
        }
    }

    fun updateDimAmount(amount: Float) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(dimAmount = amount.coerceIn(0f, 0.55f)) }
        }
    }

    fun updateTopBottomScrim(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(topBottomScrimEnabled = enabled) }
        }
    }

    fun updateLockScreenExtraDim(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(lockScreenExtraDimEnabled = enabled) }
        }
    }

    fun updateParallaxEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(parallaxEnabled = enabled) }
        }
    }

    fun updateMaterialYouSync(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(materialYouSyncOnAlbumChange = enabled) }
        }
    }

    fun updateIntervalMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(intervalMinutes = minutes) }
        }
    }

    fun updateSwitchOnUnlock(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(switchOnUnlock = enabled) }
        }
    }

    fun updateUnlockCooldownSec(sec: Int) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(unlockCooldownSec = sec.coerceIn(10, 300)) }
        }
    }

    fun updateShuffle(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(shuffleEnabled = enabled) }
        }
    }

    fun updateDayNightScheduleEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(dayNightScheduleEnabled = enabled) }
        }
    }

    fun updateDayStartHour(hour: Int) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(dayStartHour = hour.coerceIn(0, 23)) }
        }
    }

    fun updateNightStartHour(hour: Int) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(nightStartHour = hour.coerceIn(0, 23)) }
        }
    }

    fun updateNightExtraDim(amount: Float) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(nightExtraDimAmount = amount.coerceIn(0f, 0.30f)) }
        }
    }

    fun updatePauseOnPowerSave(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(pauseOnPowerSaveMode = enabled) }
        }
    }

    fun updateLowBatteryThreshold(percent: Int) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(lowBatteryThresholdPercent = percent.coerceIn(5, 40)) }
        }
    }

    fun updateInstantSwapLowBattery(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(instantSwapWhenLowBattery = enabled) }
        }
    }

    fun postMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    class Factory(private val application: LumaSlideApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(application, application.container.repository) as T
        }
    }
}
