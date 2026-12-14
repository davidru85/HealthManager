package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.model.SyncFailure
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SyncFailureMappingTest {
    @Test
    fun `given each failure when asking whether to retry then only transient says yes`() {
        assertTrue(SyncFailure.Transient.isRetryable())
        assertFalse(SyncFailure.PermissionMissing.isRetryable())
        assertFalse(SyncFailure.Unavailable.isRetryable())
        assertFalse(SyncFailure.QuotaExceeded.isRetryable())
        assertFalse(SyncFailure.StorageError.isRetryable())
        assertFalse(SyncFailure.Unexpected("x").isRetryable())
    }

    @Test
    fun `given a transient failure when asking for the backoff of attempt 1 and 2 then it doubles`() {
        assertEquals(1_000L, RetryPolicy.BACKOFF.millisForAttempt(1))
        assertEquals(2_000L, RetryPolicy.BACKOFF.millisForAttempt(2))
    }

    @Test
    fun `given a retry budget when counting attempts then four failures mean three retries`() {
        val counter = AttemptCounter(budget = RetryPolicy.MAX_RETRIES)

        repeat(4) { counter.recordAttempt() }

        assertEquals(4, counter.attempts)
        assertEquals(3, counter.retriesUsed)
        assertFalse(counter.hasBudgetLeft())
    }
}
