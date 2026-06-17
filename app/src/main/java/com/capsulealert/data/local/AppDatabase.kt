package com.capsulealert.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.capsulealert.data.local.dao.DoseLogDao
import com.capsulealert.data.local.dao.LocationDao
import com.capsulealert.data.local.dao.MedicationDao
import com.capsulealert.data.local.dao.ProfileDao
import com.capsulealert.data.local.dao.RefillDao
import com.capsulealert.data.local.dao.ReminderDao
import com.capsulealert.data.local.dao.ScheduleDao
import com.capsulealert.data.local.entity.CaregiverEntity
import com.capsulealert.data.local.entity.DoseLogEntity
import com.capsulealert.data.local.entity.MedicationEntity
import com.capsulealert.data.local.entity.PrimaryLocationEntity
import com.capsulealert.data.local.entity.ProfileEntity
import com.capsulealert.data.local.entity.RefillEntity
import com.capsulealert.data.local.entity.ReminderEntity
import com.capsulealert.data.local.entity.ScheduleEntity

@Database(
    entities = [
        ProfileEntity::class,
        MedicationEntity::class,
        ScheduleEntity::class,
        DoseLogEntity::class,
        RefillEntity::class,
        ReminderEntity::class,
        PrimaryLocationEntity::class,
        CaregiverEntity::class,
    ],
    version = 1,
    exportSchema = false, // enable + set room.schemaLocation once migrations begin
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun medicationDao(): MedicationDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun doseLogDao(): DoseLogDao
    abstract fun refillDao(): RefillDao
    abstract fun reminderDao(): ReminderDao
    abstract fun locationDao(): LocationDao

    companion object {
        const val NAME = "capsulealert.db"
    }
}
