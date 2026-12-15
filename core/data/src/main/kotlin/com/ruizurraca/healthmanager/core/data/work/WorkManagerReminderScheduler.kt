package com.ruizurraca.healthmanager.core.data.work

import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/** One daily reminder request, unique by name, with no constraints: it only reads Room. */
class WorkManagerReminderScheduler
    @Inject
    constructor(
        private val workManager: WorkManager,
    ) : ReminderScheduler {
        override fun scheduleDaily() {
            val request =
                PeriodicWorkRequest
                    .Builder(ExpiryReminderWorker::class.java, 1, TimeUnit.DAYS)
                    .build()
            workManager.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
        }

        override fun cancel() {
            workManager.cancelUniqueWork(NAME)
        }

        companion object {
            const val NAME: String = "healthmanager.expiry_reminder"
        }
    }
