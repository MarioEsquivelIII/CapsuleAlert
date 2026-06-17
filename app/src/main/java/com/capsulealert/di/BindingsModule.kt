package com.capsulealert.di

import com.capsulealert.domain.reminder.ReminderScheduler
import com.capsulealert.reminders.AlarmScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Binds interfaces to their implementations. */
@Module
@InstallIn(SingletonComponent::class)
abstract class BindingsModule {

    @Binds
    @Singleton
    abstract fun bindReminderScheduler(impl: AlarmScheduler): ReminderScheduler
}
