package com.example

import android.app.Application
import com.example.audio.TasbihSoundEngine
import com.example.data.local.PreferencesRepository
import com.example.data.local.TasbihDatabase
import com.example.data.repository.TasbihRepository

class AppContainer(application: Application) {
    val database: TasbihDatabase by lazy { TasbihDatabase.getInstance(application) }
    val preferences: PreferencesRepository by lazy { PreferencesRepository(application) }
    val repository: TasbihRepository by lazy { TasbihRepository(database, preferences) }
    val soundEngine: TasbihSoundEngine by lazy { TasbihSoundEngine(application) }
}

class TasbihApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        TasbihDatabase.seedAsync(container.database)
    }
}
