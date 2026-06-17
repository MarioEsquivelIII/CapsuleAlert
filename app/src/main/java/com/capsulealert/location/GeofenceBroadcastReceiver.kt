package com.capsulealert.location

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.capsulealert.core.common.TimeProvider
import com.capsulealert.data.local.dao.ScheduleDao
import com.capsulealert.domain.schedule.ScheduleCalculator
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Fires when the user crosses the primary-location geofence. On EXIT we count how
 * many doses are still due later today and, if any, prompt the user to pack their meds.
 */
@AndroidEntryPoint
class GeofenceBroadcastReceiver : BroadcastReceiver() {

    @Inject lateinit var scheduleDao: ScheduleDao
    @Inject lateinit var calculator: ScheduleCalculator
    @Inject lateinit var notifier: LocationNotifier
    @Inject lateinit var time: TimeProvider

    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) return
        if (event.geofenceTransition != Geofence.GEOFENCE_TRANSITION_EXIT) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val now = time.nowMillis()
                val today = time.today()
                val zone = time.zone()
                val dueLater = scheduleDao.all().sumOf { schedule ->
                    calculator.doseTimesOn(schedule, today, zone).count { it > now }
                }
                notifier.showPackMedsReminder(dueLater)
            } finally {
                pending.finish()
            }
        }
    }
}
