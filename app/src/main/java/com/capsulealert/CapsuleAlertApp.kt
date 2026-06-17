package com.capsulealert

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.capsulealert.core.common.Notifications
import com.capsulealert.data.sync.SyncWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Application entry point.
 *
 * - [@HiltAndroidApp] bootstraps dependency injection.
 * - Implements [Configuration.Provider] so WorkManager picks up the Hilt-aware
 *   [HiltWorkerFactory] (manifest disables the default initializer).
 * - Creates notification channels once at startup so reminders can post immediately.
 */
@HiltAndroidApp
class CapsuleAlertApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        SyncWorker.enqueuePeriodic(this)
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java)

        val reminders = NotificationChannel(
            Notifications.CHANNEL_REMINDERS,
            getString(R.string.channel_reminders_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = getString(R.string.channel_reminders_desc)
            enableVibration(true)
        }

        val refills = NotificationChannel(
            Notifications.CHANNEL_REFILLS,
            getString(R.string.channel_refills_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = getString(R.string.channel_refills_desc) }

        val location = NotificationChannel(
            Notifications.CHANNEL_LOCATION,
            getString(R.string.channel_location_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply { description = getString(R.string.channel_location_desc) }

        manager.createNotificationChannels(listOf(reminders, refills, location))
    }
}
