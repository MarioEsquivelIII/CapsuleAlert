package com.capsulealert.reminders

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.capsulealert.data.repository.DoseLogRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Re-arms all alarms after a reboot or app update, and regenerates today's dose
 * logs. Triggered by [BootReceiver]; runs off the main thread via WorkManager so
 * it survives the short BroadcastReceiver window.
 */
@HiltWorker
class RescheduleWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val alarmScheduler: AlarmScheduler,
    private val doseLogRepository: DoseLogRepository,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = try {
        doseLogRepository.ensureTodayDoses()
        alarmScheduler.rescheduleAll()
        Result.success()
    } catch (t: Throwable) {
        Result.retry()
    }

    companion object {
        const val UNIQUE_NAME = "reschedule_reminders"
    }
}
