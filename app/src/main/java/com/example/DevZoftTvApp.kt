package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.repository.IptvRepository

class AppContainer(application: Application) {
    private val database: AppDatabase = AppDatabase.getInstance(application)
    val preferencesManager: PreferencesManager = PreferencesManager(application)
    val iptvRepository: IptvRepository = IptvRepository(database.iptvDao())
}

class DevZoftTvApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
