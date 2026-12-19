package com.ruizurraca.healthmanager.core.data.work

import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.Duration

/**
 * Keeps the periodic sync and the expiry reminder in step with what the app is actually allowed to
 * do in the background.
 *
 * The decision tuple is deliberately narrow: `(allowed, syncInterval, onboardingCompleted)`. A
 * change to an optional permission — history, active calories, resting heart rate — must not churn
 * the periodic work, because none of them affect whether background sync can run at all.
 */
class BackgroundSyncController(
    private val healthAccess: HealthAccessRepository,
    private val settings: SettingsRepository,
    private val scheduler: SyncScheduler,
    private val reminderScheduler: ReminderScheduler,
    private val retentionScheduler: RetentionScheduler,
    private val scope: CoroutineScope,
) {
    private data class Decision(
        val allowed: Boolean,
        val syncInterval: Duration,
        val onboardingCompleted: Boolean,
    )

    /**
     * Returns the collector's job so a caller (or a test) can stop it deterministically. Retention is
     * scheduled before the collector starts and unconditionally: it is a local-only pass, so neither
     * the background permission nor onboarding has any bearing on it.
     */
    fun start(): kotlinx.coroutines.Job {
        retentionScheduler.scheduleDaily()
        return collect()
    }

    private fun collect(): kotlinx.coroutines.Job =
        scope.launch {
            combine(
                healthAccess.observePermissionState(),
                settings.settings,
            ) { permissions, appSettings ->
                Decision(
                    allowed =
                        permissions.backgroundGranted &&
                            permissions.backgroundFeatureAvailable &&
                            appSettings.onboardingCompleted,
                    syncInterval = appSettings.syncInterval,
                    onboardingCompleted = appSettings.onboardingCompleted,
                )
            }.distinctUntilChanged()
                .collect { decision -> apply(decision) }
        }

    private fun apply(decision: Decision) {
        // Onboarding gates everything: before it completes the app has no consent to run either,
        // not even the reminder.
        if (!decision.onboardingCompleted) {
            scheduler.cancel()
            reminderScheduler.cancel()
            return
        }
        // A wipe cancels the retention pass; only the process start used to schedule it again, so a
        // user who never killed the app lost detail condensation until the next launch.
        retentionScheduler.scheduleDaily()
        if (decision.allowed) {
            scheduler.schedule(decision.syncInterval)
            // A working background sync makes the nudge unnecessary.
            reminderScheduler.cancel()
        } else {
            scheduler.cancel()
            reminderScheduler.scheduleDaily()
        }
    }
}
