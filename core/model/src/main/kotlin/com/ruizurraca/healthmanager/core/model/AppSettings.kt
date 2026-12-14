package com.ruizurraca.healthmanager.core.model

import java.time.Duration
import java.time.Instant

/** User settings; defaults are literals because `:core:model` cannot see `DomainConstants`. */
data class AppSettings(
    val syncInterval: Duration = DEFAULT_SYNC_INTERVAL,
    val historyRange: Duration = DEFAULT_HISTORY_RANGE,
    val onboardingCompleted: Boolean = false,
    val pendingRevocationPrompts: Set<HealthDataType> = emptySet(),
    val lastReminderAt: Instant? = null,
    val unitsOverride: UnitSystem? = null,
) {
    init {
        require(syncInterval >= MIN_SYNC_INTERVAL) {
            "syncInterval must be at least $MIN_SYNC_INTERVAL, was $syncInterval"
        }
    }

    companion object {
        /** WorkManager's floor for periodic work; mirrors `DomainConstants.MIN_SYNC_INTERVAL`. */
        val MIN_SYNC_INTERVAL: Duration = Duration.ofMinutes(15)

        /** Mirrors `DomainConstants.DEFAULT_SYNC_INTERVAL` (ADR-006). */
        val DEFAULT_SYNC_INTERVAL: Duration = Duration.ofHours(1)

        /** Mirrors `DomainConstants.DEFAULT_HISTORY_RANGE` (ADR-009). */
        val DEFAULT_HISTORY_RANGE: Duration = Duration.ofDays(365)
    }
}
