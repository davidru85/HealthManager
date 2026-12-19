package com.ruizurraca.healthmanager.core.data.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ruizurraca.healthmanager.core.data.notification.ReminderNotifier
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.domain.sync.ExpiryReminderPolicy
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.Duration

/**
 * The daily reminder pass. Ordinary conditions always return success: "nothing to remind" is not a
 * failure, and a retry would only fire the same read again.
 */
@HiltWorker
class ExpiryReminderWorker
    @AssistedInject
    constructor(
        @Assisted context: Context,
        @Assisted params: WorkerParameters,
        private val lastSuccess: LastSyncSuccessReader,
        private val settings: SettingsRepository,
        private val notifier: ReminderNotifier,
        private val clock: Clock,
    ) : CoroutineWorker(context, params) {
        override suspend fun doWork(): Result {
            val now = clock.instant()
            val policy =
                ExpiryReminderPolicy(
                    com.ruizurraca.healthmanager.core.domain.DomainConstants.EXPIRY_REMINDER_AFTER,
                    com.ruizurraca.healthmanager.core.domain.DomainConstants.REMINDER_MIN_INTERVAL,
                )
            val due =
                policy.shouldRemind(
                    lastSuccess.latestSuccessAt(),
                    settings.settings.first().lastReminderAt,
                    now,
                )
            if (due && notifier.areEnabled()) {
                notifier.show()
                settings.setLastReminderAt(now)
            }
            // "Nothing to remind" is not a failure, and a retry would only repeat the same read.
            return Result.success()
        }
    }
