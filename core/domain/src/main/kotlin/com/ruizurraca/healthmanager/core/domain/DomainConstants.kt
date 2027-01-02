package com.ruizurraca.healthmanager.core.domain

import java.time.Duration
import java.time.LocalTime

/** Fixed domain values from `docs/tasks/README.md` §4.3; each has a test that fixes its value. */
object DomainConstants {
    val INCREMENTAL_THROTTLE: Duration = Duration.ofMinutes(5)
    val STALE_AFTER: Duration = Duration.ofHours(24)

    /** P17-01: a cached Room refresh younger than this hides the running-sync presentation. */
    val QUIET_REFRESH_AFTER: Duration = Duration.ofDays(7)
    val EXPIRY_REMINDER_AFTER: Duration = Duration.ofDays(25)
    val IMPORT_BLOCK: Duration = Duration.ofDays(7)
    val AGGREGATE_MAX_RANGE: Duration = Duration.ofDays(31)
    val NO_HISTORY_WINDOW: Duration = Duration.ofDays(30)

    /** What every type imports without being asked (ADR-030). */
    val INITIAL_IMPORT_RANGE: Duration = Duration.ofDays(30)
    const val SYNC_MAX_RETRIES: Int = 3

    /** What a new install schedules before the user picks a frequency (ADR-047). */
    val DEFAULT_SYNC_INTERVAL: Duration = Duration.ofHours(1)
    val MIN_SYNC_INTERVAL: Duration = Duration.ofMinutes(15)
    const val IN_CLAUSE_CHUNK: Int = 500

    /** Series per Room transaction when a heart-rate page is applied (ADR-033). */
    const val HR_APPLY_CHUNK: Int = 50
    val HR_DETAIL_RETENTION: Duration = Duration.ofDays(30)
    val HR_BUCKET: Duration = Duration.ofMinutes(5)
    const val SLEEP_OVERLAP_THRESHOLD: Double = 0.5
    val WEIGHT_DUPLICATE_WINDOW: Duration = Duration.ofMinutes(10)
    val HR_MINUTE_WINDOW: Duration = Duration.ofMinutes(1)
    val NAP_START_FROM: LocalTime = LocalTime.of(9, 0)
    val NAP_START_TO: LocalTime = LocalTime.of(20, 0)
    val NAP_MAX_DURATION: Duration = Duration.ofHours(3)

    /** A line on the heart-rate chart breaks past this gap; nothing is drawn across it. */
    val HEART_RATE_CHART_GAP: Duration = Duration.ofMinutes(10)
    val SPLIT_NIGHT_MAX_GAP: Duration = Duration.ofHours(2)
    val REMINDER_MIN_INTERVAL: Duration = Duration.ofDays(7)
    val SLEEP_CROSSCHECK_TOLERANCE: Duration = Duration.ofSeconds(60)
    const val READ_PAGE_SIZE: Int = 1000
    const val GENERIC_EXERCISE_TYPE_CODE: Int = 0
    val STARTUP_BUDGET: Duration = Duration.ofMillis(500)
}
