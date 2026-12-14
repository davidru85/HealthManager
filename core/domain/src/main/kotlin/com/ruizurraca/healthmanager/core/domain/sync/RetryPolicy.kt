package com.ruizurraca.healthmanager.core.domain.sync

import java.time.Duration

/** Bounded exponential backoff: one second, then doubling per one-based retry. */
data class RetryPolicy(
    val maxRetries: Int = 3,
    val baseDelay: Duration = Duration.ofSeconds(1),
) {
    init {
        require(maxRetries >= 0) { "maxRetries must not be negative" }
        require(!baseDelay.isNegative && !baseDelay.isZero) { "baseDelay must be positive" }
    }

    fun delayFor(attempt: Int): Duration {
        require(attempt in 1..maxRetries) { "attempt must be in 1..$maxRetries" }
        return baseDelay.multipliedBy(1L shl (attempt - 1))
    }
}
