package com.capsulealert.data.repository

import com.capsulealert.core.common.TimeProvider
import com.capsulealert.data.local.DoseStatus
import com.capsulealert.data.local.SyncStatus
import com.capsulealert.data.local.dao.DoseLogDao
import com.capsulealert.data.local.dao.MedicationDao
import com.capsulealert.data.local.dao.RefillDao
import com.capsulealert.data.local.dao.ScheduleDao
import com.capsulealert.data.local.entity.DoseLogEntity
import com.capsulealert.domain.model.AdherenceStats
import com.capsulealert.domain.model.TodayDose
import com.capsulealert.domain.schedule.ScheduleCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Owns dose-log lifecycle: materialising the day's expected doses as PENDING rows,
 * recording taken/skipped/missed, decrementing refill counts, and computing adherence.
 */
@Singleton
class DoseLogRepository @Inject constructor(
    private val doseLogDao: DoseLogDao,
    private val medicationDao: MedicationDao,
    private val scheduleDao: ScheduleDao,
    private val refillDao: RefillDao,
    private val calculator: ScheduleCalculator,
    private val time: TimeProvider,
) {
    /** Emits the day's doses joined with medication info, ordered by time. */
    fun observeToday(): Flow<List<TodayDose>> {
        val (from, to) = dayBounds(time.today())
        return combine(
            doseLogDao.observeBetween(from, to),
            medicationDao.observeActiveWithDetails(),
        ) { logs, meds ->
            val byId = meds.associateBy { it.medication.id }
            logs.mapNotNull { log ->
                val med = byId[log.medicationId]?.medication ?: return@mapNotNull null
                TodayDose(
                    logId = log.id,
                    medicationId = log.medicationId,
                    medicationName = med.name,
                    strength = med.strength,
                    colorHex = med.color,
                    doseAmount = byId[log.medicationId]?.schedules
                        ?.firstOrNull { it.id == log.scheduleId }?.doseAmount,
                    scheduledTime = log.scheduledTime,
                    status = log.status,
                    withFood = med.withFood,
                )
            }.sortedBy { it.scheduledTime }
        }
    }

    /**
     * Ensure a PENDING [DoseLogEntity] exists for every dose due today across all
     * active medications. Idempotent: skips times that already have a log. Also
     * flips any overdue PENDING doses (from earlier) to MISSED.
     */
    suspend fun ensureTodayDoses() {
        val today = time.today()
        val (from, to) = dayBounds(today)
        val zone = time.zone()
        val now = time.nowMillis()

        // Deterministic ids + upsert make this idempotent across runs; this set just
        // avoids redundant writes within a single invocation.
        val seen = mutableSetOf<Pair<String, Long>>() // scheduleId + scheduledTime

        scheduleDao.all().forEach { schedule ->
            calculator.doseTimesOn(schedule, today, zone).forEach { dueAt ->
                val id = deterministicId(schedule.id, dueAt)
                if (seen.add(schedule.id to dueAt)) {
                    doseLogDao.upsert(
                        DoseLogEntity(
                            id = id,
                            medicationId = schedule.medicationId,
                            scheduleId = schedule.id,
                            scheduledTime = dueAt,
                            status = if (dueAt < now - MISSED_CUTOFF_MS) DoseStatus.MISSED else DoseStatus.PENDING,
                            takenAt = null,
                            note = null,
                            createdAt = now,
                            updatedAt = now,
                            syncStatus = SyncStatus.PENDING,
                        ),
                    )
                }
            }
        }
        // Mark anything still pending well past its time as missed.
        doseLogDao.markOverdueMissed(cutoff = now - MISSED_CUTOFF_MS, now = now)
    }

    /**
     * Create-or-get the PENDING log for a specific fired dose and return its id.
     * Used by [com.capsulealert.reminders.ReminderReceiver] so notification actions
     * can mark the exact dose taken/skipped.
     */
    suspend fun ensureDoseLog(medicationId: String, scheduleId: String, scheduledTime: Long): String {
        val id = deterministicId(scheduleId, scheduledTime)
        if (doseLogDao.getById(id) == null) {
            val now = time.nowMillis()
            doseLogDao.upsert(
                DoseLogEntity(
                    id = id,
                    medicationId = medicationId,
                    scheduleId = scheduleId,
                    scheduledTime = scheduledTime,
                    status = DoseStatus.PENDING,
                    takenAt = null,
                    note = null,
                    createdAt = now,
                    updatedAt = now,
                    syncStatus = SyncStatus.PENDING,
                ),
            )
        }
        return id
    }

    suspend fun markTaken(logId: String) = resolve(logId, DoseStatus.TAKEN, decrementRefill = true)

    suspend fun markSkipped(logId: String) = resolve(logId, DoseStatus.SKIPPED, decrementRefill = false)

    private suspend fun resolve(logId: String, status: DoseStatus, decrementRefill: Boolean) {
        val log = doseLogDao.getById(logId) ?: return
        val now = time.nowMillis()
        val late = status == DoseStatus.TAKEN && now - log.scheduledTime > LATE_THRESHOLD_MS
        doseLogDao.update(
            log.copy(
                status = if (late) DoseStatus.LATE else status,
                takenAt = if (status == DoseStatus.TAKEN) now else null,
                updatedAt = now,
                syncStatus = SyncStatus.PENDING,
            ),
        )
        if (decrementRefill) {
            refillDao.forMedication(log.medicationId)?.let { refill ->
                refillDao.upsert(
                    refill.copy(
                        currentCount = (refill.currentCount - 1).coerceAtLeast(0.0),
                        updatedAt = now,
                        syncStatus = SyncStatus.PENDING,
                    ),
                )
            }
        }
    }

    /** Adherence over the trailing [days] window. */
    suspend fun adherence(days: Int = 30): AdherenceStats {
        val to = time.nowMillis()
        val from = to - days * DAY_MS
        val taken = doseLogDao.countByStatus(from, to, DoseStatus.TAKEN) +
            doseLogDao.countByStatus(from, to, DoseStatus.LATE)
        val resolved = doseLogDao.countResolved(from, to)
        return AdherenceStats(takenCount = taken, resolvedCount = resolved, streakDays = 0)
    }

    fun observeForMedication(medicationId: String): Flow<List<DoseLogEntity>> =
        doseLogDao.observeForMedication(medicationId)

    /** Recent resolved/pending doses across all meds, newest first (for History). */
    fun observeRecent(days: Int = 30): Flow<List<TodayDose>> {
        val to = time.nowMillis()
        val from = to - days * DAY_MS
        return combine(
            doseLogDao.observeBetween(from, to),
            medicationDao.observeActiveWithDetails(),
        ) { logs, meds ->
            val byId = meds.associateBy { it.medication.id }
            logs.mapNotNull { log ->
                val med = byId[log.medicationId]?.medication ?: return@mapNotNull null
                TodayDose(
                    logId = log.id,
                    medicationId = log.medicationId,
                    medicationName = med.name,
                    strength = med.strength,
                    colorHex = med.color,
                    doseAmount = null,
                    scheduledTime = log.scheduledTime,
                    status = log.status,
                    withFood = med.withFood,
                )
            }.sortedByDescending { it.scheduledTime }
        }
    }

    private fun dayBounds(date: LocalDate): Pair<Long, Long> {
        val zone = time.zone()
        val from = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val to = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
        return from to to
    }

    /** Stable id for a (schedule, time) pair so re-generation never duplicates. */
    private fun deterministicId(scheduleId: String, dueAt: Long): String =
        UUID.nameUUIDFromBytes("$scheduleId@$dueAt".toByteArray()).toString()

    companion object {
        private const val DAY_MS = 24L * 60 * 60 * 1000
        private const val MISSED_CUTOFF_MS = 4L * 60 * 60 * 1000  // 4h past due => missed
        private const val LATE_THRESHOLD_MS = 60L * 60 * 1000     // taken >1h late => LATE
    }
}
