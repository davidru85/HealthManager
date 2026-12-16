package com.ruizurraca.healthmanager.core.data.sync

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * An expired token used to be an `IllegalArgumentException` that nothing caught, so the type failed
 * on every run from then on. These pin the recovery window and the days it must recompute.
 */
class TokenExpiredRecoveryTest {
    private val now = Instant.parse("2026-12-16T12:00:00Z")
    private val zone = ZoneId.of("UTC")
    private val recovery = ResyncRecovery(Clock.fixed(now, zone), zone)

    @Test
    fun `given a success 100 days ago without history then the window is the 30-day floor`() {
        val plan = recovery.plan(lastSuccessAt = now.minusSeconds(100 * 86_400L), historyGranted = false, capDays = 365)

        assertTrue(plan.start >= now.minusSeconds(30 * 86_400L))
    }

    @Test
    fun `given a success 10 days ago with history then the window reaches 40 days back`() {
        // `maxOf(success - 30 days, now - cap)`: with history the cap is the full range, so the
        // anchor wins and the re-read starts 40 days ago.
        val plan = recovery.plan(lastSuccessAt = now.minusSeconds(10 * 86_400L), historyGranted = true, capDays = 365)

        assertEquals(now.minusSeconds(40 * 86_400L), plan.start)
    }

    @Test
    fun `given a success 10 days ago without history then the floor caps it at 30 days`() {
        // Without the history permission the reach is 30 days, so the anchor is clipped: claiming
        // 40 would describe a read the app is not allowed to make.
        val plan = recovery.plan(lastSuccessAt = now.minusSeconds(10 * 86_400L), historyGranted = false, capDays = 365)

        assertEquals(now.minusSeconds(30 * 86_400L), plan.start)
    }

    @Test
    fun `given history and a 100-day success then the window reaches 130 days`() {
        val plan = recovery.plan(lastSuccessAt = now.minusSeconds(100 * 86_400L), historyGranted = true, capDays = 365)

        assertEquals(now.minusSeconds(130 * 86_400L), plan.start)
    }

    @Test
    fun `given no success then the cap decides the window, not the margin`() {
        // `windowEnd - cap`, per P5 §4: there is no success to step back from.
        val plan = recovery.plan(lastSuccessAt = null, historyGranted = true, capDays = 365)

        assertEquals(now.minusSeconds(365 * 86_400L), plan.start)
    }

    @Test
    fun `given a plan then every day it touches is dirty`() {
        val plan = recovery.plan(lastSuccessAt = now.minusSeconds(2 * 86_400L), historyGranted = false, capDays = 365)

        val days = recovery.dirtyDays(plan)

        // Window start is 32 days back (10-day success minus the 30-day margin, capped at 30 days
        // without history, so 30 days back to now), both ends included: 31 local days.
        assertEquals(31, days.size)
        assertTrue(LocalDate.of(2026, 12, 16) in days)
        assertFalse(LocalDate.of(2026, 12, 17) in days)
    }
}
