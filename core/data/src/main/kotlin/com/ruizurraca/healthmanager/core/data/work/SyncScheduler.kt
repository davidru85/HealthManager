package com.ruizurraca.healthmanager.core.data.work

import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import java.time.Duration
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** How the app asks for the periodic sync; the test replaces it to assert the request it builds. */
interface SyncScheduler {
    fun schedule(interval: Duration)

    fun cancel()
}

/**
 * The one periodic request, unique by name. KEEP means calling this twice does not create a second
 * chain; a changed interval needs UPDATE, which the caller chooses explicitly so a settings change
 * takes effect instead of being silently ignored.
 */
@Singleton
class WorkManagerSyncScheduler
    @Inject
    constructor(
        private val workManager: WorkManager,
    ) : SyncScheduler {
        override fun schedule(interval: Duration) {
            val minutes = interval.toMinutes()
            require(minutes >= PeriodicWorkRequest.MIN_PERIODIC_INTERVAL_MILLIS / MINUTE_MS) {
                "the periodic interval must be at least 15 minutes"
            }
            val request =
                PeriodicWorkRequest
                    .Builder(SyncWorker::class.java, minutes, TimeUnit.MINUTES)
                    .setConstraints(constraints())
                    .build()
            workManager.enqueueUniquePeriodicWork(
                WorkNames.PERIODIC_SYNC,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }

        override fun cancel() {
            workManager.cancelUniqueWork(WorkNames.PERIODIC_SYNC)
        }

        private fun constraints(): Constraints =
            Constraints
                .Builder()
                // Battery not low and no network requirement: Health Connect is a local service, so a
                // network constraint would stop the sync for no reason.
                .setRequiresBatteryNotLow(true)
                .build()

        private companion object {
            const val MINUTE_MS = 60_000L
        }
    }
