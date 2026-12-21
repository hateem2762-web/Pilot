package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.core.PilotConfig
import com.example.data.PilotDatabase
import com.example.data.PilotRepository
import com.example.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application container providing local repositories and notification channels.
 * Note: Firebase App Check is initialized strictly inside MainActivity.onCreate(intent).
 */
class PilotApplication : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var pilotRepository: PilotRepository
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = PreferencesRepository(this)
        pilotRepository = PilotRepository(PilotDatabase.getInstance(this).pilotDao())
        createNotificationChannels()

        appScope.launch {
            pilotRepository.seedDefaultsIfEmpty()
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val overlayChannel = NotificationChannel(
                PilotConfig.CHANNEL_OVERLAY,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_desc)
                setShowBadge(false)
            }
            val captureChannel = NotificationChannel(
                PilotConfig.CHANNEL_CAPTURE,
                getString(R.string.notif_capture_channel),
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(overlayChannel)
            manager.createNotificationChannel(captureChannel)
        }
    }
}
