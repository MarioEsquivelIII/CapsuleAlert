package com.capsulealert.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.capsulealert.core.common.IntentKeys
import com.capsulealert.core.common.TimeProvider
import com.capsulealert.data.local.dao.MedicationDao
import com.capsulealert.data.local.dao.ScheduleDao
import com.capsulealert.data.repository.DoseLogRepository
import com.capsulealert.domain.schedule.ScheduleCalculator
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Handles fired dose alarms and notification actions.
 *
 * - ACTION_REMINDER_FIRED → ensure the dose log exists, post the notification, then
 *   schedule the *next* occurrence so reminders keep rolling forward.
 * - ACTION_MARK_TAKEN / ACTION_SKIP → resolve the dose and dismiss the notification.
 * - ACTION_SNOOZE → re-arm a +10 minute alarm.
 *
 * Uses goAsync() so suspend repository work completes after onReceive returns.
 */
@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {

    @Inject lateinit var doseLogRepository: DoseLogRepository
    @Inject lateinit var alarmScheduler: AlarmScheduler
    @Inject lateinit var notifier: ReminderNotifier
    @Inject lateinit var medicationDao: MedicationDao
    @Inject lateinit var scheduleDao: ScheduleDao
    @Inject lateinit var calculator: ScheduleCalculator
    @Inject lateinit var time: TimeProvider

    override fun onReceive(context: Context, intent: Intent) {
        val medicationId = intent.getStringExtra(IntentKeys.EXTRA_MEDICATION_ID) ?: return
        val scheduleId = intent.getStringExtra(IntentKeys.EXTRA_SCHEDULE_ID) ?: return
        val scheduledTime = intent.getLongExtra(IntentKeys.EXTRA_SCHEDULED_TIME, 0L)
        val requestCode = intent.getIntExtra(IntentKeys.EXTRA_REQUEST_CODE, scheduleId.hashCode())

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    IntentKeys.ACTION_REMINDER_FIRED ->
                        onFired(medicationId, scheduleId, scheduledTime, requestCode)

                    IntentKeys.ACTION_MARK_TAKEN -> {
                        val logId = doseLogRepository.ensureDoseLog(medicationId, scheduleId, scheduledTime)
                        doseLogRepository.markTaken(logId)
                        notifier.cancel(requestCode)
                    }

                    IntentKeys.ACTION_SKIP -> {
                        val logId = doseLogRepository.ensureDoseLog(medicationId, scheduleId, scheduledTime)
                        doseLogRepository.markSkipped(logId)
                        notifier.cancel(requestCode)
                    }

                    IntentKeys.ACTION_SNOOZE -> {
                        notifier.cancel(requestCode)
                        alarmScheduler.scheduleNext(scheduleId, medicationId, time.nowMillis() + SNOOZE_MS)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun onFired(
        medicationId: String,
        scheduleId: String,
        scheduledTime: Long,
        requestCode: Int,
    ) {
        val med = medicationDao.getById(medicationId) ?: return
        doseLogRepository.ensureDoseLog(medicationId, scheduleId, scheduledTime)

        val dose = scheduleDao.forMedication(medicationId).firstOrNull { it.id == scheduleId }?.doseAmount
        val title = "Time for ${med.name}"
        val body = buildString {
            dose?.let { append(it) }
            med.strength?.let { if (isNotEmpty()) append(" • "); append(it) }
            if (med.withFood) { if (isNotEmpty()) append(" • "); append("Take with food") }
        }.ifEmpty { "Tap to mark as taken" }

        notifier.showDoseReminder(
            notificationId = requestCode,
            medicationId = medicationId,
            scheduleId = scheduleId,
            scheduledTime = scheduledTime,
            requestCode = requestCode,
            title = title,
            body = body,
        )

        // Roll forward: arm the next occurrence for this schedule.
        val schedule = scheduleDao.forMedication(medicationId).firstOrNull { it.id == scheduleId } ?: return
        val next = calculator.nextDoseAfter(schedule, time.nowMillis(), time.zone())
        if (next != null) alarmScheduler.scheduleNext(scheduleId, medicationId, next)
    }

    companion object {
        private const val SNOOZE_MS = 10L * 60 * 1000
    }
}
