package com.capsulealert.reminders

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.capsulealert.R
import com.capsulealert.core.common.IntentKeys
import com.capsulealert.core.common.Notifications
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Builds and posts the dose reminder notification with Taken / Snooze / Skip actions. */
@Singleton
class ReminderNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun showDoseReminder(
        notificationId: Int,
        medicationId: String,
        scheduleId: String,
        scheduledTime: Long,
        requestCode: Int,
        title: String,
        body: String,
    ) {
        if (!hasPermission()) return

        val notification = NotificationCompat.Builder(context, Notifications.CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .addAction(0, context.getString(R.string.action_taken),
                actionIntent(IntentKeys.ACTION_MARK_TAKEN, notificationId, medicationId, scheduleId, scheduledTime, requestCode))
            .addAction(0, context.getString(R.string.action_snooze),
                actionIntent(IntentKeys.ACTION_SNOOZE, notificationId, medicationId, scheduleId, scheduledTime, requestCode))
            .addAction(0, context.getString(R.string.action_skip),
                actionIntent(IntentKeys.ACTION_SKIP, notificationId, medicationId, scheduleId, scheduledTime, requestCode))
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    fun cancel(notificationId: Int) {
        context.getSystemService(NotificationManager::class.java).cancel(notificationId)
    }

    private fun actionIntent(
        action: String,
        notificationId: Int,
        medicationId: String,
        scheduleId: String,
        scheduledTime: Long,
        requestCode: Int,
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            this.action = action
            putExtra(IntentKeys.EXTRA_MEDICATION_ID, medicationId)
            putExtra(IntentKeys.EXTRA_SCHEDULE_ID, scheduleId)
            putExtra(IntentKeys.EXTRA_SCHEDULED_TIME, scheduledTime)
            putExtra(IntentKeys.EXTRA_REQUEST_CODE, notificationId)
        }
        // Distinct request code per action so they don't collide.
        return PendingIntent.getBroadcast(
            context, requestCode * 10 + action.hashCode() and 0x7FFFFFFF, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
}
