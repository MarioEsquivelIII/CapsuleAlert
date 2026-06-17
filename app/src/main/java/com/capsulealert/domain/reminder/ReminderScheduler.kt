package com.capsulealert.domain.reminder

/**
 * Abstraction over the OS alarm layer so repositories/use cases can (re)schedule
 * reminders without depending on Android's AlarmManager directly. Implemented by
 * [com.capsulealert.reminders.AlarmScheduler].
 */
interface ReminderScheduler {
    /** Schedule the next occurrence for every active schedule of a medication. */
    suspend fun scheduleForMedication(medicationId: String)

    /** Cancel and clear all pending alarms for a medication (e.g. on archive). */
    suspend fun cancelForMedication(medicationId: String)

    /** Re-arm every scheduled reminder (used after reboot / app update). */
    suspend fun rescheduleAll()

    /** True if the OS will honour exact alarms right now (API 31+ permission gate). */
    fun canScheduleExact(): Boolean
}
