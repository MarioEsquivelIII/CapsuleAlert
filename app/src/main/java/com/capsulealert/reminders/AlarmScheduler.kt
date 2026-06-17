package com.capsulealert.reminders

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.capsulealert.core.common.IntentKeys
import com.capsulealert.core.common.TimeProvider
import com.capsulealert.data.local.ReminderStatus
import com.capsulealert.data.local.dao.MedicationDao
import com.capsulealert.data.local.dao.ReminderDao
import com.capsulealert.data.local.dao.ScheduleDao
import com.capsulealert.data.local.entity.ReminderEntity
import com.capsulealert.domain.reminder.ReminderScheduler
import com.capsulealert.domain.schedule.ScheduleCalculator
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Real implementation of [ReminderScheduler] backed by [AlarmManager].
 *
 * Reliability strategy:
 * - Uses [AlarmManager.setAlarmClock] which is the most Doze-resistant exact alarm
 *   and the only one that keeps firing in idle without the exact-alarm permission
 *   churn of setExactAndAllowWhileIdle on some OEMs.
 * - Each schedule has ONE pending reminder at a time; when it fires the receiver
 *   schedules the next occurrence (rolling window) — avoids flooding AlarmManager.
 * - On API 31+ we check [AlarmManager.canScheduleExactAlarms]; if denied we fall
 *   back to an inexact [AlarmManager.setAndAllowWhileIdle] and flag isExact=false.
 */
@Singleton
class AlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val scheduleDao: ScheduleDao,
    private val medicationDao: MedicationDao,
    private val reminderDao: ReminderDao,
    private val calculator: ScheduleCalculator,
    private val time: TimeProvider,
) : ReminderScheduler {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    override suspend fun scheduleForMedication(medicationId: String) {
        val med = medicationDao.getById(medicationId) ?: return
        if (!med.isActive) return cancelForMedication(medicationId)

        scheduleDao.forMedication(medicationId).forEach { schedule ->
            val next = calculator.nextDoseAfter(schedule, time.nowMillis(), time.zone()) ?: return@forEach
            scheduleNext(scheduleId = schedule.id, medicationId = medicationId, triggerAt = next)
        }
    }

    /** Schedule (or replace) the single next alarm for one schedule. */
    suspend fun scheduleNext(scheduleId: String, medicationId: String, triggerAt: Long) {
        val existing = reminderDao.forSchedule(scheduleId).firstOrNull()
        val requestCode = existing?.requestCode ?: nextRequestCode()
        val exact = canScheduleExact()

        val reminder = ReminderEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            scheduleId = scheduleId,
            medicationId = medicationId,
            nextTriggerAt = triggerAt,
            requestCode = requestCode,
            isExact = exact,
            status = ReminderStatus.SCHEDULED,
            updatedAt = time.nowMillis(),
        )
        reminderDao.upsert(reminder)
        setAlarm(reminder)
    }

    override suspend fun cancelForMedication(medicationId: String) {
        scheduleDao.forMedication(medicationId).forEach { schedule ->
            reminderDao.forSchedule(schedule.id).forEach { cancelAlarm(it.requestCode) }
            reminderDao.deleteForSchedule(schedule.id)
        }
    }

    override suspend fun rescheduleAll() {
        // Re-derive the next occurrence for every active schedule (post-reboot).
        val schedules = scheduleDao.all()
        for (schedule in schedules) {
            val med = medicationDao.getById(schedule.medicationId) ?: continue
            if (!med.isActive) continue
            val next = calculator.nextDoseAfter(schedule, time.nowMillis(), time.zone()) ?: continue
            scheduleNext(schedule.id, schedule.medicationId, next)
        }
    }

    override fun canScheduleExact(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) alarmManager.canScheduleExactAlarms() else true

    @SuppressLint("MissingPermission") // USE_EXACT_ALARM declared; runtime gate above.
    private fun setAlarm(reminder: ReminderEntity) {
        val pending = buildPendingIntent(reminder)
        if (reminder.isExact) {
            val showIntent = buildPendingIntent(reminder) // tap target for the alarm-clock chip
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(reminder.nextTriggerAt, showIntent),
                pending,
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                reminder.nextTriggerAt,
                pending,
            )
        }
    }

    private fun cancelAlarm(requestCode: Int) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = IntentKeys.ACTION_REMINDER_FIRED
        }
        val pending = PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        pending?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
    }

    private fun buildPendingIntent(reminder: ReminderEntity): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = IntentKeys.ACTION_REMINDER_FIRED
            putExtra(IntentKeys.EXTRA_SCHEDULE_ID, reminder.scheduleId)
            putExtra(IntentKeys.EXTRA_MEDICATION_ID, reminder.medicationId)
            putExtra(IntentKeys.EXTRA_SCHEDULED_TIME, reminder.nextTriggerAt)
            putExtra(IntentKeys.EXTRA_REQUEST_CODE, reminder.requestCode)
        }
        return PendingIntent.getBroadcast(
            context, reminder.requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private suspend fun nextRequestCode(): Int = reminderDao.maxRequestCode() + 1
}
