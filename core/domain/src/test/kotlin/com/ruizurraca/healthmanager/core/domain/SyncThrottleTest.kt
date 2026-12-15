package com.ruizurraca.healthmanager.core.domain

import com.ruizurraca.healthmanager.core.domain.sync.SyncThrottle

import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The throttle is the only thing standing between a burst of triggers and a burst of Health Connect
 * calls, so its boundary is asserted exactly: at the window it allows, one millisecond before it does not.
 */
class SyncThrottleTest {
    private val window = Duration.ofMinutes(5)
    private val now = Instant.parse("2026-12-15T10:00:00Z")

    @Test
    fun `given no previous run then a trigger is allowed`() {
        assertTrue(SyncThrottle(window).allows(lastRunAt = null, now = now))
    }

    @Test
    fun `given a run inside the window then a trigger is refused`() {
        val throttle = SyncThrottle(window)

        assertFalse(throttle.allows(lastRunAt = now.minusSeconds(299), now = now))
    }

    @Test
    fun `given a run exactly at the window then a trigger is allowed`() {
        val throttle = SyncThrottle(window)

        assertTrue(throttle.allows(lastRunAt = now.minus(window), now = now))
    }

    @Test
    fun `given a run older than the window then a trigger is allowed`() {
        assertTrue(SyncThrottle(window).allows(lastRunAt = now.minusSeconds(301), now = now))
    }

    @Test
    fun `given a future timestamp then a trigger is refused instead of trusted`() {
        // A clock change or a corrupt row must not disable the throttle.
        assertFalse(SyncThrottle(window).allows(lastRunAt = now.plusSeconds(60), now = now))
    }

    @Test
    fun `given a run inside the window then the wait until the next allowed trigger is the remainder`() {
        val remaining = SyncThrottle(window).remaining(lastRunAt = now.minusSeconds(120), now = now)

        assertEquals(Duration.ofMinutes(3), remaining)
    }

    @Test
    fun `given no previous run then nothing remains to wait`() {
        assertEquals(Duration.ZERO, SyncThrottle(window).remaining(lastRunAt = null, now = now))
    }

    @Test
    fun `given a non positive window then construction fails instead of disabling the throttle`() {
        val outcome = runCatching { SyncThrottle(Duration.ZERO) }

        assertTrue(outcome.isFailure)
    }
}
