package com.capsulealert.domain.schedule

import com.capsulealert.data.local.ScheduleType
import com.capsulealert.data.local.entity.ScheduleEntity
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/**
 * Pure functions that turn a [ScheduleEntity] into concrete dose times.
 * Kept free of Android/Room dependencies so it can be unit-tested directly.
 */
class ScheduleCalculator @Inject constructor() {

    /** Epoch-millis dose times for [schedule] on [date], in the given [zone]. */
    fun doseTimesOn(schedule: ScheduleEntity, date: LocalDate, zone: ZoneId): List<Long> {
        if (!isActiveOn(schedule, date, zone)) return emptyList()

        return when (schedule.type) {
            ScheduleType.TIMES_OF_DAY -> {
                if (!occursOnDay(schedule.daysOfWeek, date.dayOfWeek)) emptyList()
                else schedule.times.map { minutes ->
                    date.atStartOfDay(zone).plusMinutes(minutes.toLong()).toInstant().toEpochMilli()
                }
            }

            ScheduleType.INTERVAL_HOURS -> {
                val interval = schedule.intervalHours ?: return emptyList()
                if (interval <= 0) return emptyList()
                val dayStart = date.atStartOfDay(zone)
                generateSequence(0) { it + 1 }
                    .map { dayStart.plusHours((it * interval).toLong()) }
                    .takeWhile { it.toLocalDate() == date }
                    .map { it.toInstant().toEpochMilli() }
                    .toList()
            }

            // AS_NEEDED doses are user-initiated; no scheduled times.
            ScheduleType.AS_NEEDED -> emptyList()
        }
    }

    /** The next dose time strictly after [afterMillis], scanning up to [lookaheadDays]. */
    fun nextDoseAfter(
        schedule: ScheduleEntity,
        afterMillis: Long,
        zone: ZoneId,
        lookaheadDays: Int = 14,
    ): Long? {
        val startDate = Instant.ofEpochMilli(afterMillis).atZone(zone).toLocalDate()
        for (offset in 0..lookaheadDays) {
            val date = startDate.plusDays(offset.toLong())
            val next = doseTimesOn(schedule, date, zone).firstOrNull { it > afterMillis }
            if (next != null) return next
        }
        return null
    }

    private fun isActiveOn(schedule: ScheduleEntity, date: LocalDate, zone: ZoneId): Boolean {
        val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        if (dayEnd <= schedule.startDate) return false
        val end = schedule.endDate ?: return true
        return dayStart <= end
    }

    private fun occursOnDay(mask: Int, day: DayOfWeek): Boolean {
        if (mask == 0) return true // 0 = every day
        val bit = 1 shl (day.value - 1) // Monday = bit 0
        return mask and bit != 0
    }
}
