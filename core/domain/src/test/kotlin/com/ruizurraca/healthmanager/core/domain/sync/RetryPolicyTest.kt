package com.ruizurraca.healthmanager.core.domain.sync

import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RetryPolicyTest {
    @Test
    fun `given retry attempts then the delay doubles from one second`() {
        val policy = RetryPolicy()

        assertEquals(Duration.ofSeconds(1), policy.delayFor(1))
        assertEquals(Duration.ofSeconds(2), policy.delayFor(2))
        assertEquals(Duration.ofSeconds(4), policy.delayFor(3))
    }

    @Test
    fun `given an attempt outside the budget then it is rejected`() {
        val policy = RetryPolicy(maxRetries = 2)

        assertFailsWith<IllegalArgumentException> { policy.delayFor(0) }
        assertFailsWith<IllegalArgumentException> { policy.delayFor(3) }
    }

    @Test
    fun `given an invalid policy then it is rejected`() {
        assertFailsWith<IllegalArgumentException> { RetryPolicy(maxRetries = -1) }
        assertFailsWith<IllegalArgumentException> { RetryPolicy(baseDelay = Duration.ZERO) }
    }
}
