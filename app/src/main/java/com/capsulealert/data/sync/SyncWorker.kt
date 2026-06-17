package com.capsulealert.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.capsulealert.BuildConfig
import com.capsulealert.data.local.SyncStatus
import com.capsulealert.data.local.dao.MedicationDao
import com.capsulealert.data.remote.dto.toDto
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import java.util.concurrent.TimeUnit

/**
 * Offline-first sync. Room is the source of truth; this worker pushes rows marked
 * PENDING to Supabase and (TODO) pulls remote changes since the last sync.
 *
 * Conflict policy for the MVP: last-write-wins by `updated_at` via Postgrest upsert.
 *
 * Only medications are pushed here as the reference implementation; schedules,
 * dose_logs, refills and locations follow the same shape (read pending → toDto →
 * upsert → mark SYNCED).
 */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val client: SupabaseClient,
    private val medicationDao: MedicationDao,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // Not configured yet (e.g. dev build without keys): treat as a successful no-op.
        if (BuildConfig.SUPABASE_URL.isBlank()) return Result.success()

        return try {
            pushMedications()
            // TODO pull: select rows where updated_at > lastSyncedAt, upsert into Room.
            Result.success()
        } catch (t: Throwable) {
            Result.retry()
        }
    }

    private suspend fun pushMedications() {
        val pending = medicationDao.pending()
        if (pending.isEmpty()) return
        client.from("medications").upsert(pending.map { it.toDto() })
        pending.forEach { medicationDao.setSyncStatus(it.id, SyncStatus.SYNCED) }
    }

    companion object {
        const val UNIQUE_NAME = "supabase_sync"

        /** Schedule a periodic, network-constrained sync. Call once at app start. */
        fun enqueuePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<SyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build(),
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
