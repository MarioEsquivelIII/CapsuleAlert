package com.capsulealert.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.capsulealert.data.local.DoseStatus
import com.capsulealert.data.local.MedicationForm
import com.capsulealert.data.local.ReminderStatus
import com.capsulealert.data.local.ScheduleType
import com.capsulealert.data.local.SyncStatus

/**
 * Room entities. Primary keys are client-generated UUID strings so a row keeps a
 * stable identity across offline creation and later cloud sync (no id remapping).
 * Every syncable row carries [updatedAt] (epoch millis, UTC) and [syncStatus] to
 * drive the last-write-wins sync in SyncWorker.
 */

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val displayName: String?,
    val birthYear: Int?,
    val timezone: String,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
)

@Entity(
    tableName = "medications",
    indices = [Index("userId"), Index("isActive")],
)
data class MedicationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val name: String,
    val strength: String?,          // e.g. "20 mg"
    val form: MedicationForm,
    val color: String?,             // hex for the MedAvatar
    val shape: String?,
    val instructions: String?,
    val withFood: Boolean,
    val photoUrl: String?,
    val isActive: Boolean = true,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
)

@Entity(
    tableName = "schedules",
    indices = [Index("medicationId")],
)
data class ScheduleEntity(
    @PrimaryKey val id: String,
    val medicationId: String,
    val type: ScheduleType,
    /** Minutes-from-midnight for TIMES_OF_DAY (e.g. [480, 1200] = 08:00, 20:00). */
    val times: List<Int>,
    /** Bitmask Mon..Sun (bit 0 = Monday). 0x7F = every day. */
    val daysOfWeek: Int,
    val intervalHours: Int?,        // for INTERVAL_HOURS
    val doseAmount: String?,        // e.g. "1 tablet"
    val startDate: Long,
    val endDate: Long?,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
)

@Entity(
    tableName = "dose_logs",
    indices = [Index("medicationId"), Index("scheduleId"), Index("scheduledTime"), Index("status")],
)
data class DoseLogEntity(
    @PrimaryKey val id: String,
    val medicationId: String,
    val scheduleId: String,
    val scheduledTime: Long,        // when the dose was due (epoch millis)
    val status: DoseStatus,
    val takenAt: Long?,             // when the user actually acted
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
)

@Entity(
    tableName = "refills",
    indices = [Index(value = ["medicationId"], unique = true)],
)
data class RefillEntity(
    @PrimaryKey val id: String,
    val medicationId: String,
    val currentCount: Double,       // pills or ml remaining
    val unit: String,               // "pills" | "ml"
    val dosesPerDay: Double,
    val thresholdDays: Int,         // alert when days-remaining <= this
    val lastRefillDate: Long?,
    val pharmacyNote: String?,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
)

@Entity(
    tableName = "reminders",
    indices = [Index("scheduleId"), Index(value = ["requestCode"], unique = true)],
)
data class ReminderEntity(
    @PrimaryKey val id: String,
    val scheduleId: String,
    val medicationId: String,
    val nextTriggerAt: Long,
    /** Stable PendingIntent request code so alarms can be updated/cancelled. */
    val requestCode: Int,
    val isExact: Boolean,
    val status: ReminderStatus = ReminderStatus.SCHEDULED,
    val updatedAt: Long,
)

@Entity(tableName = "locations")
data class PrimaryLocationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val label: String,              // e.g. "Home"
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Float,
    val geofenceEnabled: Boolean,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
)

/** Phase 4 — schema reserved; not wired into the MVP UI yet. */
@Entity(tableName = "caregivers")
data class CaregiverEntity(
    @PrimaryKey val id: String,
    val patientUserId: String,
    val caregiverUserId: String?,
    val caregiverEmail: String,
    val relationship: String?,
    val permission: String,         // CaregiverPermission.name
    val inviteStatus: String,       // PENDING | ACCEPTED | DECLINED
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
)
