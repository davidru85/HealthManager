package com.ruizurraca.healthmanager.core.data.work

import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/** One daily local-only pass: battery-not-low, no network, KEEP so a repeated start is harmless. */
class WorkManagerRetentionScheduler
    @Inject
    constructor(
        private val workManager: WorkManager,
    ) : RetentionScheduler {
        override fun scheduleDaily() {
            val request =
                PeriodicWorkRequest
                    .Builder(HeartRateRetentionWorker::class.java, 1, TimeUnit.DAYS)
                    .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
                    .build()
            workManager.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        override fun cancel() {
            workManager.cancelUniqueWork(NAME)
        }

        companion object {
            const val NAME: String = "healthmanager.hr_retention"
        }
    }
