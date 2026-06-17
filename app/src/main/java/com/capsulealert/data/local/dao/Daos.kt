package com.capsulealert.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.capsulealert.data.local.DoseStatus
import com.capsulealert.data.local.SyncStatus
import com.capsulealert.data.local.entity.DoseLogEntity
import com.capsulealert.data.local.entity.MedicationEntity
import com.capsulealert.data.local.entity.PrimaryLocationEntity
import com.capsulealert.data.local.entity.ProfileEntity
import com.capsulealert.data.local.entity.RefillEntity
import com.capsulealert.data.local.entity.ReminderEntity
import com.capsulealert.data.local.entity.ScheduleEntity
import com.capsulealert.data.local.relation.MedicationWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Upsert suspend fun upsert(profile: ProfileEntity)
    @Query("SELECT * FROM profiles WHERE id = :id") fun observe(id: String): Flow<ProfileEntity?>
    @Query("SELECT * FROM profiles WHERE syncStatus = 'PENDING'") suspend fun pending(): List<ProfileEntity>
}

@Dao
interface MedicationDao {
    @Upsert suspend fun upsert(medication: MedicationEntity)

    @Transaction
    @Query("SELECT * FROM medications WHERE isActive = 1 ORDER BY name COLLATE NOCASE")
    fun observeActiveWithDetails(): Flow<List<MedicationWithDetails>>

    @Transaction
    @Query("SELECT * FROM medications WHERE id = :id")
    fun observeWithDetails(id: String): Flow<MedicationWithDetails?>

    @Query("SELECT * FROM medications WHERE id = :id")
    suspend fun getById(id: String): MedicationEntity?

    @Query("UPDATE medications SET isActive = 0, updatedAt = :now, syncStatus = 'PENDING' WHERE id = :id")
    suspend fun archive(id: String, now: Long)

    @Query("SELECT * FROM medications WHERE syncStatus = 'PENDING'")
    suspend fun pending(): List<MedicationEntity>

    @Query("UPDATE medications SET syncStatus = :status WHERE id = :id")
    suspend fun setSyncStatus(id: String, status: SyncStatus)
}

@Dao
interface ScheduleDao {
    @Upsert suspend fun upsert(schedule: ScheduleEntity)
    @Upsert suspend fun upsertAll(schedules: List<ScheduleEntity>)

    @Query("SELECT * FROM schedules WHERE medicationId = :medicationId")
    suspend fun forMedication(medicationId: String): List<ScheduleEntity>

    @Query("SELECT * FROM schedules")
    suspend fun all(): List<ScheduleEntity>

    @Query("DELETE FROM schedules WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM schedules WHERE syncStatus = 'PENDING'")
    suspend fun pending(): List<ScheduleEntity>
}

@Dao
interface DoseLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(log: DoseLogEntity)
    @Update suspend fun update(log: DoseLogEntity)
    @Upsert suspend fun upsert(log: DoseLogEntity)

    @Query("SELECT * FROM dose_logs WHERE id = :id")
    suspend fun getById(id: String): DoseLogEntity?

    /** Logs for a day window, newest first (for the Home "Today" timeline). */
    @Query("SELECT * FROM dose_logs WHERE scheduledTime BETWEEN :from AND :to ORDER BY scheduledTime")
    fun observeBetween(from: Long, to: Long): Flow<List<DoseLogEntity>>

    @Query("SELECT * FROM dose_logs WHERE medicationId = :medicationId ORDER BY scheduledTime DESC")
    fun observeForMedication(medicationId: String): Flow<List<DoseLogEntity>>

    /** Adherence numerator/denominator over a window. */
    @Query("SELECT COUNT(*) FROM dose_logs WHERE scheduledTime BETWEEN :from AND :to AND status = :status")
    suspend fun countByStatus(from: Long, to: Long, status: DoseStatus): Int

    @Query("SELECT COUNT(*) FROM dose_logs WHERE scheduledTime BETWEEN :from AND :to AND status != 'PENDING'")
    suspend fun countResolved(from: Long, to: Long): Int

    /** Overdue PENDING doses past their cutoff become MISSED. */
    @Query("UPDATE dose_logs SET status = 'MISSED', updatedAt = :now, syncStatus = 'PENDING' WHERE status = 'PENDING' AND scheduledTime < :cutoff")
    suspend fun markOverdueMissed(cutoff: Long, now: Long)

    @Query("SELECT * FROM dose_logs WHERE syncStatus = 'PENDING'")
    suspend fun pending(): List<DoseLogEntity>
}

@Dao
interface RefillDao {
    @Upsert suspend fun upsert(refill: RefillEntity)

    @Query("SELECT * FROM refills WHERE medicationId = :medicationId")
    suspend fun forMedication(medicationId: String): RefillEntity?

    @Query("SELECT * FROM refills")
    fun observeAll(): Flow<List<RefillEntity>>

    @Query("SELECT * FROM refills WHERE syncStatus = 'PENDING'")
    suspend fun pending(): List<RefillEntity>
}

@Dao
interface ReminderDao {
    @Upsert suspend fun upsert(reminder: ReminderEntity)
    @Query("SELECT * FROM reminders WHERE status = 'SCHEDULED'") suspend fun scheduled(): List<ReminderEntity>
    @Query("SELECT * FROM reminders WHERE scheduleId = :scheduleId") suspend fun forSchedule(scheduleId: String): List<ReminderEntity>
    @Query("DELETE FROM reminders WHERE scheduleId = :scheduleId") suspend fun deleteForSchedule(scheduleId: String)
    @Query("SELECT COALESCE(MAX(requestCode), 1000) FROM reminders") suspend fun maxRequestCode(): Int
}

@Dao
interface LocationDao {
    @Upsert suspend fun upsert(location: PrimaryLocationEntity)
    @Query("SELECT * FROM locations WHERE userId = :userId LIMIT 1") fun observePrimary(userId: String): Flow<PrimaryLocationEntity?>
    @Query("SELECT * FROM locations WHERE geofenceEnabled = 1") suspend fun enabled(): List<PrimaryLocationEntity>
    @Query("SELECT * FROM locations WHERE syncStatus = 'PENDING'") suspend fun pending(): List<PrimaryLocationEntity>
}
