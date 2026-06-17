package com.capsulealert.data.local

import androidx.room.TypeConverter

/**
 * Room type converters. Enums are stored as their name; the list of dose times
 * (minutes-from-midnight) is stored as a comma-separated string to avoid a
 * separate table for the MVP.
 */
class Converters {

    @TypeConverter
    fun fromIntList(value: List<Int>?): String =
        value?.joinToString(",") ?: ""

    @TypeConverter
    fun toIntList(value: String?): List<Int> =
        value?.takeIf { it.isNotBlank() }
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?: emptyList()

    @TypeConverter fun fromSyncStatus(v: SyncStatus) = v.name
    @TypeConverter fun toSyncStatus(v: String) = SyncStatus.valueOf(v)

    @TypeConverter fun fromMedicationForm(v: MedicationForm) = v.name
    @TypeConverter fun toMedicationForm(v: String) = MedicationForm.valueOf(v)

    @TypeConverter fun fromScheduleType(v: ScheduleType) = v.name
    @TypeConverter fun toScheduleType(v: String) = ScheduleType.valueOf(v)

    @TypeConverter fun fromDoseStatus(v: DoseStatus) = v.name
    @TypeConverter fun toDoseStatus(v: String) = DoseStatus.valueOf(v)

    @TypeConverter fun fromReminderStatus(v: ReminderStatus) = v.name
    @TypeConverter fun toReminderStatus(v: String) = ReminderStatus.valueOf(v)
}
