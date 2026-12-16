package com.ruizurraca.healthmanager.core.data.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * The periodic entry point. It goes through the coordinator for the same reason the foreground
 * trigger does: a background run must not overlap a foreground one.
 *
 * Failures map to WorkManager results rather than being swallowed: a transient failure is retried,
 * a quota failure is retried (it clears by itself), and anything terminal succeeds so the periodic
 * chain is not killed by a state the next run may resolve.
 */
@HiltWorker
class SyncWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val coordinator: SyncCoordinator,
        private val logger: com.ruizurraca.healthmanager.core.data.sync.SyncLogger,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result =
            try {
                coordinator.sync(SyncTrigger.PERIODIC)
                Result.success()
            } catch (cancellation: kotlinx.coroutines.CancellationException) {
                // The worker was stopped; WorkManager decides what happens next.
                throw cancellation
            } catch (failure: com.ruizurraca.healthmanager.core.data.sync.SyncRunFailure) {
                resultFor(failure.failure)
            }

        /**
         * Only a transient failure is worth an immediate retry. A missing permission, an unavailable
         * Health Connect or an unexpected defect cannot be fixed by retrying, and retrying burns the
         * quota; the next periodic run is soon enough.
         */
        private fun resultFor(failure: com.ruizurraca.healthmanager.core.model.SyncFailure): Result {
            logger.logFailure("periodic sync: ${failure::class.simpleName}")
            return if (failure is com.ruizurraca.healthmanager.core.model.SyncFailure.Transient) {
                Result.retry()
            } else {
                Result.success()
            }
        }
    }
