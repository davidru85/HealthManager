package com.ruizurraca.healthmanager.core.data.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateRetention
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Condenses old heart-rate detail into buckets. A Room failure is retried a bounded number of
 * times: each date commits on its own, so a retry resumes instead of repeating finished work.
 */
@HiltWorker
class HeartRateRetentionWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val retention: HeartRateRetention,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result =
            try {
                retention.run()
                Result.success()
            } catch (error: android.database.sqlite.SQLiteException) {
                // Only the storage failure class is retried; anything else is not this worker's.
                if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
            }

        private companion object {
            const val MAX_RETRIES = 3
        }
    }
