package com.ruizurraca.healthmanager.core.domain.sync

import java.time.Duration
import java.time.Instant

/**
 * When to nudge the user to sync before Health Connect drops the data.
 *
 * Three conditions, all required: a success exists (no reminder before the first sync), its age
 * reached [after], and either no reminder was ever shown or the last one is at least
 * [minInterval] old. Without the last rule a daily worker would notify every day.
 */
class ExpiryReminderPolicy(
    private val after: Duration,
    private val minInterval: Duration,
) {
    init {
        require(!after.isNegative && !after.isZero) { "the reminder threshold must be positive" }
        require(!minInterval.isNegative && !minInterval.isZero) { "the reminder interval must be positive" }
    }

    fun shouldRemind(
        lastSuccessAt: Instant?,
        lastReminderAt: Instant?,
        now: Instant,
    ): Boolean {
        if (lastSuccessAt == null) return false
        if (lastSuccessAt.plus(after).isAfter(now)) return false
        if (lastReminderAt == null) return true
        return !lastReminderAt.plus(minInterval).isAfter(now)
    }
}
