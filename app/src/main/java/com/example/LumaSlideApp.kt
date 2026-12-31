package com.example

import android.app.Application
import com.example.data.WallpaperRepository
import com.example.data.image.ImageOptimizerCache
import com.example.data.local.LumaDatabase
import com.example.data.local.SettingsDataStore

class AppContainer(application: Application) {
    private val database: LumaDatabase = LumaDatabase.getInstance(application)
    val settingsStore: SettingsDataStore = SettingsDataStore(application)
    val imageCache: ImageOptimizerCache = ImageOptimizerCache(application)
    val repository: WallpaperRepository = WallpaperRepository(
        context = application,
        dao = database.lumaDao(),
        settingsStore = settingsStore,
        imageCache = imageCache
    )
}

class LumaSlideApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
