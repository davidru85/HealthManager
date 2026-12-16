package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncFailure
import java.io.IOException

/**
 * One type's sync sequence in the exact order the design requires: token before any read, cursor
 * stored only after the drain succeeded, nothing advanced on failure.
 *
 * The steps are injected so the order is testable without a device. Exception classes that reach
 * this runner are the SDK's own, caught by type; anything else propagates untouched.
 */
class TypeSyncRunner(
    val type: HealthDataType,
    private val tokenStep: suspend () -> String,
    private val readStep: suspend () -> Int,
    private val applyStep: suspend () -> Unit,
    private val drainStep: suspend () -> Unit,
    private val markSuccess: suspend () -> Unit,
    private val markFailure: suspend (SyncFailure) -> Unit,
    private val storeToken: suspend (String) -> Unit,
    private val mapper: SyncExceptionMapper = SyncExceptionMapper { },
    /**
     * Runs the bounded re-read after a token expired. Null means the caller has no recovery and the
     * failure propagates, which is better than pretending a resync happened.
     */
    private val resyncStep: (suspend () -> Unit)? = null,
) {
    /**
     * Returns the number of pages read.
     *
     * A transient failure is retried with the fixed 1 s / 2 s / 4 s backoff, up to the budget. Every
     * retry re-runs the whole sequence from a fresh token: a page that committed is idempotent to
     * re-apply, and resuming from a half-applied page would skip data. Committed pages and the
     * stored token remain as persisted.
     *
     * Cancellation propagates immediately: it never counts as a failure and never sleeps.
     */
    suspend fun run(): Int {
        val counter = AttemptCounter(RetryPolicy.MAX_RETRIES)
        while (true) {
            counter.recordAttempt()
            val outcome = runCatching { runOnce() }
            val error = outcome.exceptionOrNull()
            if (error == null) return outcome.getOrThrow()
            when (classify(error, counter)) {
                Decision.Done -> throw error
                Decision.Retry ->
                    // Suspending on purpose: a cancelled run must abort the wait, not finish it.
                    kotlinx.coroutines.delay(RetryPolicy.BACKOFF.millisForAttempt(counter.retriesUsed))
            }
        }
    }

    private enum class Decision { Retry, Done }

    /**
     * Whether this attempt is retried, and whether it counts as the run's failure.
     *
     * Cancellation is rethrown untouched — it is control flow, not a failure — and a permission
     * failure is UI state that is never counted. The failure is marked **here**, once, only when no
     * retry remains: counting inside each attempt would turn one bad run into four consecutive
     * failures.
     */
    private suspend fun classify(
        error: Throwable,
        counter: AttemptCounter,
    ): Decision {
        val failure = failureFor(error)
        // A cancelled run is control flow; a permission failure is UI state. Neither is counted.
        val retry =
            failure != null &&
                failure.isRetryable() &&
                counter.hasBudgetLeft() &&
                error !is TokenExpiredException
        return if (retry) {
            Decision.Retry
        } else {
            // Counted once, at the end of the run, never per attempt.
            failure?.let { markFailure(it) }
            Decision.Done
        }
    }

    /** Null for the errors that are not sync failures at all. */
    private fun failureFor(error: Throwable): SyncFailure? =
        when (error) {
            is kotlinx.coroutines.CancellationException -> throw error
            is SecurityException -> null
            is TokenExpiredException -> mapper.map(error)
            else -> mapper.map(error)
        }

    private suspend fun runOnce(): Int =
        try {
            val token = tokenStep()
            val pages = readStep()
            applyStep()
            drainStep()
            // The cursor moves only once every page and the drain are done: a half-applied page
            // must be re-read from the old token, never skipped.
            storeToken(token)
            markSuccess()
            pages
        } catch (error: TokenExpiredException) {
            // A token older than the server keeps is not a failure to retry: the type re-reads a
            // window and reconciles orphans, or it would fail on every run from now on.
            val recover = resyncStep
            // No recovery available: let the attempt loop decide whether this counts as a failure.
            if (recover == null) throw error
            recover()
            markSuccess()
            0
        }
}
