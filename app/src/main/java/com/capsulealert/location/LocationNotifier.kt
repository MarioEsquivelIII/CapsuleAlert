package com.capsulealert.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.capsulealert.R
import com.capsulealert.core.common.Notifications
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Posts the "you're leaving home — did you pack your meds?" safeguard notification. */
@Singleton
class LocationNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun showPackMedsReminder(medicationCountDueLater: Int) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        val body = if (medicationCountDueLater > 0) {
            "You have $medicationCountDueLater dose(s) due later today. Did you bring your medication?"
        } else {
            "Heading out? Don't forget your medication."
        }

        val notification = NotificationCompat.Builder(context, Notifications.CHANNEL_LOCATION)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Leaving home")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    companion object {
        private const val NOTIFICATION_ID = 90_001
    }
}
