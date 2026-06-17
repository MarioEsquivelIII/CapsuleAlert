package com.capsulealert.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

/**
 * Alarms are cleared by the OS on reboot / app replacement. This receiver enqueues
 * [RescheduleWorker] to re-arm every reminder. We hand off to WorkManager rather
 * than doing the work inline because the BroadcastReceiver window is too short for
 * DB + alarm work.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            -> {
                val request = OneTimeWorkRequestBuilder<RescheduleWorker>().build()
                WorkManager.getInstance(context).enqueueUniqueWork(
                    RescheduleWorker.UNIQUE_NAME,
                    ExistingWorkPolicy.REPLACE,
                    request,
                )
            }
        }
    }
}
