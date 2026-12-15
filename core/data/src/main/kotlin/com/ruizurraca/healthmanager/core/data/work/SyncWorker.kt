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
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result =
            try {
                coordinator.sync(SyncTrigger.PERIODIC)
                Result.success()
            } catch (error: SecurityException) {
                // A missing permission is a UI state; retrying cannot fix it and would burn quota.
                Result.success()
            } catch (error: java.io.IOException) {
                Result.retry()
            } catch (error: IllegalStateException) {
                Result.retry()
            }
    }
