package com.capsulealert.data.repository

import com.capsulealert.core.common.TimeProvider
import com.capsulealert.data.local.dao.MedicationDao
import com.capsulealert.data.local.dao.RefillDao
import com.capsulealert.data.local.dao.ScheduleDao
import com.capsulealert.data.local.entity.MedicationEntity
import com.capsulealert.data.local.entity.RefillEntity
import com.capsulealert.data.local.entity.ScheduleEntity
import com.capsulealert.data.local.relation.MedicationWithDetails
import com.capsulealert.domain.reminder.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single point of truth for medication data. Writes go to Room first (offline-first),
 * are marked PENDING for sync, then reminders are (re)scheduled. SyncWorker later
 * pushes PENDING rows to Supabase.
 */
@Singleton
class MedicationRepository @Inject constructor(
    private val medicationDao: MedicationDao,
    private val scheduleDao: ScheduleDao,
    private val refillDao: RefillDao,
    private val reminderScheduler: ReminderScheduler,
    private val time: TimeProvider,
) {
    fun observeActive(): Flow<List<MedicationWithDetails>> = medicationDao.observeActiveWithDetails()

    fun observe(id: String): Flow<MedicationWithDetails?> = medicationDao.observeWithDetails(id)

    /**
     * Create or update a medication together with its schedules and optional refill.
     * Returns the medication id. Triggers reminder rescheduling for this medication.
     */
    suspend fun save(
        medication: MedicationEntity,
        schedules: List<ScheduleEntity>,
        refill: RefillEntity?,
    ): String {
        val now = time.nowMillis()
        val med = medication.copy(updatedAt = now, syncStatus = com.capsulealert.data.local.SyncStatus.PENDING)
        medicationDao.upsert(med)

        // Replace the medication's schedules wholesale (simple + correct for the MVP).
        scheduleDao.forMedication(med.id).forEach { scheduleDao.delete(it.id) }
        scheduleDao.upsertAll(schedules.map { it.copy(medicationId = med.id, updatedAt = now) })

        refill?.let { refillDao.upsert(it.copy(medicationId = med.id, updatedAt = now)) }

        reminderScheduler.scheduleForMedication(med.id)
        return med.id
    }

    suspend fun archive(id: String) {
        medicationDao.archive(id, time.nowMillis())
        reminderScheduler.cancelForMedication(id)
    }

    /** Convenience factory for a brand-new medication row with a fresh UUID. */
    fun newMedicationId(): String = UUID.randomUUID().toString()
}
