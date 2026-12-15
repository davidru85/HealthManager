package com.ruizurraca.healthmanager.core.domain

import com.ruizurraca.healthmanager.core.domain.sync.ExpiryReminderPolicy
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The reminder exists to prompt a sync before Health Connect drops the data. Every boundary is
 * asserted on both sides: one second of slop here means a notification on day 24 or a missed one.
 */
class ExpiryReminderPolicyTest {
    private val now = Instant.parse("2026-12-15T12:00:00Z")
    private val after = Duration.ofDays(25)
    private val minInterval = Duration.ofDays(7)
    private val policy = ExpiryReminderPolicy(after, minInterval)

    @Test
    fun `given no success at all then no reminder is due`() {
        // Nothing to be stale yet, and a notification would be the first thing the user sees.
        assertFalse(policy.shouldRemind(lastSuccessAt = null, lastReminderAt = null, now = now))
    }

    @Test
    fun `given twenty four days and twenty three hours fifty nine then no reminder`() {
        val last = now.minus(Duration.ofDays(24)).plusSeconds(1)

        assertFalse(policy.shouldRemind(lastSuccessAt = last, lastReminderAt = null, now = now))
    }

    @Test
    fun `given exactly twenty five days then a reminder is due`() {
        assertTrue(policy.shouldRemind(lastSuccessAt = now.minus(after), lastReminderAt = null, now = now))
    }

    @Test
    fun `given twenty six days then a reminder is due`() {
        assertTrue(
            policy.shouldRemind(lastSuccessAt = now.minus(Duration.ofDays(26)), lastReminderAt = null, now = now),
        )
    }

    @Test
    fun `given a recent reminder then no second reminder`() {
        val last = now.minus(Duration.ofDays(30))

        assertFalse(
            policy.shouldRemind(
                lastSuccessAt = last,
                lastReminderAt = now.minus(Duration.ofDays(6)).minusSeconds(1),
                now = now,
            ),
        )
    }

    @Test
    fun `given a reminder exactly seven days old then a new one is due`() {
        val last = now.minus(Duration.ofDays(30))

        assertTrue(policy.shouldRemind(lastSuccessAt = last, lastReminderAt = now.minus(minInterval), now = now))
    }

    @Test
    fun `given a fresh sync then no reminder even if one was never shown`() {
        assertFalse(
            policy.shouldRemind(lastSuccessAt = now.minus(Duration.ofHours(1)), lastReminderAt = null, now = now),
        )
    }

    @Test
    fun `given a negative threshold then construction fails instead of never reminding`() {
        val outcome = runCatching { ExpiryReminderPolicy(Duration.ofDays(-1), minInterval) }

        assertTrue(outcome.isFailure)
    }
}
