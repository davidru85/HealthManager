package com.ruizurraca.healthmanager.core.domain.sync

import java.time.Duration
import java.time.Instant

/**
 * The minimum spacing between two sync runs. A run exactly one window old is allowed; anything
 * newer is refused. A timestamp in the future is refused too: a clock change must not disable the
 * throttle, which is the only thing between a burst of triggers and a burst of SDK calls.
 */
class SyncThrottle(
    private val window: Duration,
) {
    init {
        require(!window.isNegative && !window.isZero) { "the throttle window must be positive" }
    }

    fun allows(
        lastRunAt: Instant?,
        now: Instant,
    ): Boolean = lastRunAt == null || !now.isBefore(lastRunAt.plus(window))

    /** How long until a trigger would be allowed; zero when one is allowed now. */
    fun remaining(
        lastRunAt: Instant?,
        now: Instant,
    ): Duration {
        if (lastRunAt == null) return Duration.ZERO
        val until = lastRunAt.plus(window)
        return if (now.isBefore(until)) Duration.between(now, until) else Duration.ZERO
    }
}
