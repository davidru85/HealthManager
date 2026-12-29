package com.ruizurraca.healthmanager.core.data.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

/**
 * The periodic entry point. It goes through the coordinator for the same reason the foreground
 * trigger does: a background run must not overlap a foreground one.
 *
 * It does nothing, and touches no `sync_state` row, when the background read permission or feature
 * is missing: a run in that state would only mark every type as `PermissionMissing`.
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
        private val healthAccess: com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository,
        private val logger: com.ruizurraca.healthmanager.core.data.sync.SyncLogger,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            // A periodic run without the background read permission has nothing to read, and the
            // engine would report every type as PermissionMissing and touch their sync_state rows.
            var allowed = false
            com.ruizurraca.healthmanager.core.data.sync.guardedSuspend(logger, "periodic permission check") {
                healthAccess.refreshPermissionState()
                val state = healthAccess.observePermissionState().first()
                allowed = state.backgroundGranted && state.backgroundFeatureAvailable
            }
            if (!allowed) return Result.success()
            return try {
                val report = coordinator.sync(SyncTrigger.PERIODIC)
                // The engine turns a type failure into a result instead of throwing, so the old code
                // always returned success and `Result.retry()` was practically unreachable.
                resultFor(report)
            } catch (cancellation: kotlinx.coroutines.CancellationException) {
                // The worker was stopped; WorkManager decides what happens next.
                throw cancellation
            } catch (failure: com.ruizurraca.healthmanager.core.data.sync.SyncRunFailure) {
                resultFor(failure.failure)
            }
        }

        /** A whole-run failure: the engine itself threw before it could produce results. */
        private fun resultFor(failure: com.ruizurraca.healthmanager.core.model.SyncFailure): Result {
            logger.logFailure("periodic sync: ${failure::class.simpleName}")
            return retryOrSucceed(failure == com.ruizurraca.healthmanager.core.model.SyncFailure.Transient)
        }

        /** A partial failure: any type reporting a transient reason is worth another attempt. */
        private fun resultFor(report: com.ruizurraca.healthmanager.core.model.SyncReport): Result {
            val transient =
                report.results.values.any {
                    it is com.ruizurraca.healthmanager.core.model.TypeSyncResult.Failed &&
                        it.failure == com.ruizurraca.healthmanager.core.model.SyncFailure.Transient
                }
            if (transient) logger.logFailure("periodic sync: transient type failure")
            return retryOrSucceed(transient)
        }

        /**
         * Only a transient failure is worth an immediate retry, and WorkManager's own attempt count
         * is the cap: after `SYNC_MAX_RETRIES` attempts the periodic schedule takes over. A missing
         * permission, an unavailable Health Connect or an unexpected defect cannot be fixed by
         * retrying, and retrying burns the quota.
         */
        private fun retryOrSucceed(retry: Boolean): Result =
            if (retry && runAttemptCount < com.ruizurraca.healthmanager.core.domain.DomainConstants.SYNC_MAX_RETRIES) {
                Result.retry()
            } else {
                Result.success()
            }
    }
