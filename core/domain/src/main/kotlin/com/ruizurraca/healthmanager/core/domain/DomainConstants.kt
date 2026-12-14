package com.ruizurraca.healthmanager.core.domain

import java.time.Duration

/** Fixed domain values from `docs/tasks/README.md` §4.3; each has a test that fixes its value. */
object DomainConstants {
    val INCREMENTAL_THROTTLE: Duration = Duration.ofMinutes(5)
    val STALE_AFTER: Duration = Duration.ofHours(24)
    val EXPIRY_REMINDER_AFTER: Duration = Duration.ofDays(25)
    val IMPORT_BLOCK: Duration = Duration.ofDays(7)
    val AGGREGATE_MAX_RANGE: Duration = Duration.ofDays(31)
    val NO_HISTORY_WINDOW: Duration = Duration.ofDays(30)
    val DEFAULT_HISTORY_RANGE: Duration = Duration.ofDays(365)
    const val SYNC_MAX_RETRIES: Int = 3
    val DEFAULT_SYNC_INTERVAL: Duration = Duration.ofHours(1)
    val MIN_SYNC_INTERVAL: Duration = Duration.ofMinutes(15)
}
