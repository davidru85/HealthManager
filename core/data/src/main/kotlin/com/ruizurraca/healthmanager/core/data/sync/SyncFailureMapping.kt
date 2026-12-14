package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.model.SyncFailure

/** Retry classification and the fixed budget from SYNC_ENGINE §8. */
object RetryPolicy {
    const val MAX_RETRIES = 3
    val BACKOFF = BackoffSchedule(baseMillis = 1_000L)

    /** Attempt numbers start at 1; the schedule is 1 s, 2 s, 4 s. */
    class BackoffSchedule(
        private val baseMillis: Long,
    ) {
        fun millisForAttempt(attempt: Int): Long = baseMillis shl (attempt - 1)
    }
}

/** Only a transient failure is retried; quota and storage are not, never by heuristic. */
fun SyncFailure.isRetryable(): Boolean = this is SyncFailure.Transient

/** Counts attempts and retries for one sync run; the budget is the number of retries. */
class AttemptCounter(
    private val budget: Int = RetryPolicy.MAX_RETRIES,
) {
    var attempts: Int = 0
        private set

    val retriesUsed: Int get() = (attempts - 1).coerceAtLeast(0)

    fun recordAttempt() {
        attempts++
    }

    fun hasBudgetLeft(): Boolean = retriesUsed < budget
}
