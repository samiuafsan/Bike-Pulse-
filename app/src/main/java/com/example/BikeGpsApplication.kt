package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.example.data.local.AppDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.repository.BikeRepository
import org.osmdroid.config.Configuration
import java.io.File

class BikeGpsApplication : Application() {

    lateinit var database: AppDatabase
        private set
    lateinit var settingsDataStore: SettingsDataStore
        private set
    lateinit var repository: BikeRepository
        private set

    override fun onCreate() {
        super.onCreate()
        configureOsmdroid()
        createNotificationChannel()

        database = AppDatabase.getInstance(this)
        settingsDataStore = SettingsDataStore(this)
        repository = BikeRepository(database, settingsDataStore)
    }

    private fun configureOsmdroid() {
        val prefs = getSharedPreferences("osmdroid_prefs", Context.MODE_PRIVATE)
        Configuration.getInstance().load(this, prefs)
        Configuration.getInstance().userAgentValue = "$packageName/1.0 (BikeGPSMileage)"
        val basePath = File(cacheDir, "osmdroid")
        val tileCache = File(basePath, "tiles")
        tileCache.mkdirs()
        Configuration.getInstance().osmdroidBasePath = basePath
        Configuration.getInstance().osmdroidTileCache = tileCache
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_TRACKING_ID,
                getString(R.string.notification_channel_tracking),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notification_channel_tracking_desc)
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_TRACKING_ID = "bike_gps_tracking_channel"
    }
}
