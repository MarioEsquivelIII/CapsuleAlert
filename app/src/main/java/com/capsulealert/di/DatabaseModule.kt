package com.capsulealert.di

import android.content.Context
import androidx.room.Room
import com.capsulealert.data.local.AppDatabase
import com.capsulealert.data.local.dao.DoseLogDao
import com.capsulealert.data.local.dao.LocationDao
import com.capsulealert.data.local.dao.MedicationDao
import com.capsulealert.data.local.dao.ProfileDao
import com.capsulealert.data.local.dao.RefillDao
import com.capsulealert.data.local.dao.ReminderDao
import com.capsulealert.data.local.dao.ScheduleDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
            .fallbackToDestructiveMigration() // MVP: no migrations yet
            .build()

    @Provides fun provideProfileDao(db: AppDatabase): ProfileDao = db.profileDao()
    @Provides fun provideMedicationDao(db: AppDatabase): MedicationDao = db.medicationDao()
    @Provides fun provideScheduleDao(db: AppDatabase): ScheduleDao = db.scheduleDao()
    @Provides fun provideDoseLogDao(db: AppDatabase): DoseLogDao = db.doseLogDao()
    @Provides fun provideRefillDao(db: AppDatabase): RefillDao = db.refillDao()
    @Provides fun provideReminderDao(db: AppDatabase): ReminderDao = db.reminderDao()
    @Provides fun provideLocationDao(db: AppDatabase): LocationDao = db.locationDao()

    @Provides
    @Singleton
    fun provideClock(): Clock = Clock.systemDefaultZone()
}
