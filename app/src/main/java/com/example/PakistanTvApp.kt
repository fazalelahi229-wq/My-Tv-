package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.network.NetworkMonitor
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.ChannelRepository

class AppContainer(application: Application) {
    private val database: AppDatabase = AppDatabase.getInstance(application)
    val channelRepository: ChannelRepository = ChannelRepository(database.channelDao())
    val preferencesRepository: UserPreferencesRepository = UserPreferencesRepository(application)
    val networkMonitor: NetworkMonitor = NetworkMonitor(application)
}

class PakistanTvApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
