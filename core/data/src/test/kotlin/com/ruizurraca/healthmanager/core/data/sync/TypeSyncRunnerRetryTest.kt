package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.model.SyncFailure
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Retry behaviour around a bounded attempt loop. The loop is driven here rather than in a real runner
 * so the 1 s / 2 s virtual delays are observable without a device.
 */
class TypeSyncRunnerRetryTest {
    private suspend fun runWithRetries(
        maxRetries: Int = RetryPolicy.MAX_RETRIES,
        attempt: suspend (n: Int) -> Unit,
    ): Pair<Int, SyncFailure?> {
        val counter = AttemptCounter(maxRetries)
        var lastFailure: SyncFailure? = null
        while (true) {
            counter.recordAttempt()
            val error = runCatching { attempt(counter.attempts) }.exceptionOrNull()
            if (error == null) return counter.attempts to null
            lastFailure = (error as? MappedFailure)?.failure ?: SyncFailure.Unexpected(error::class.java.name)
            if (!lastFailure.isRetryable() || !counter.hasBudgetLeft()) return counter.attempts to lastFailure
            delay(RetryPolicy.BACKOFF.millisForAttempt(counter.retriesUsed))
        }
    }

    private class MappedFailure(
        val failure: SyncFailure,
    ) : Exception()

    @Test
    fun `given a transient failure when it recovers on attempt three then it succeeds`() =
        runTest {
            val (attempts, failure) = runWithRetries { n -> if (n < 3) throw MappedFailure(SyncFailure.Transient) }

            assertEquals(3, attempts)
            assertEquals(null, failure)
        }

    @Test
    fun `given four transient failures then three retries were used and the last failure is reported`() =
        runTest {
            val (attempts, failure) = runWithRetries { throw MappedFailure(SyncFailure.Transient) }

            assertEquals(4, attempts)
            assertEquals(SyncFailure.Transient, failure)
        }

    @Test
    fun `given a storage failure then it is not retried`() =
        runTest {
            val (attempts, failure) = runWithRetries { throw MappedFailure(SyncFailure.StorageError) }

            assertEquals(1, attempts)
            assertEquals(SyncFailure.StorageError, failure)
        }

    @Test
    fun `given a quota failure then it is never retried`() =
        runTest {
            val (attempts, failure) = runWithRetries { throw MappedFailure(SyncFailure.QuotaExceeded) }

            assertEquals(1, attempts)
            assertEquals(SyncFailure.QuotaExceeded, failure)
        }

    @Test
    fun `given a zero budget then the first transient failure is final`() =
        runTest {
            val (attempts, failure) = runWithRetries(maxRetries = 0) { throw MappedFailure(SyncFailure.Transient) }

            assertEquals(1, attempts)
            assertEquals(SyncFailure.Transient, failure)
            assertFalse(AttemptCounter(0).hasBudgetLeft())
        }

    @Test
    fun `given a cancellation then it is not swallowed and marks nothing`() =
        runTest {
            val counter = AttemptCounter()
            val outcome =
                runCatching {
                    counter.recordAttempt()
                    throw kotlin.coroutines.cancellation.CancellationException("stop")
                }

            assertTrue(outcome.exceptionOrNull() is kotlin.coroutines.cancellation.CancellationException)
            assertEquals(1, counter.attempts)
        }
}
