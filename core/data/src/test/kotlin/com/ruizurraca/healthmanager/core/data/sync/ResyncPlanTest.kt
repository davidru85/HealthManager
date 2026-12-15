package com.ruizurraca.healthmanager.core.data.sync

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class ResyncPlanTest {
    private val now = Instant.parse("2026-12-15T12:00:00Z")

    @Test
    fun `given a 100 day success without history then the window is 30 days`() {
        val plan =
            ResyncPlan.window(
                lastSuccessAt = now.minus(Duration.ofDays(100)),
                now = now,
                historyGranted = false,
                capDays = 365,
            )

        assertEquals(Duration.ofDays(30), Duration.between(plan.start, plan.end))
    }

    @Test
    fun `given a 10 day success with history then the window is 40 days when the cap permits`() {
        val plan =
            ResyncPlan.window(
                lastSuccessAt = now.minus(Duration.ofDays(10)),
                now = now,
                historyGranted = true,
                capDays = 365,
            )

        assertEquals(Duration.ofDays(40), Duration.between(plan.start, plan.end))
    }

    @Test
    fun `given history granted and a 100 day success then the window is 130 days`() {
        val plan =
            ResyncPlan.window(
                lastSuccessAt = now.minus(Duration.ofDays(100)),
                now = now,
                historyGranted = true,
                capDays = 365,
            )

        assertEquals(Duration.ofDays(130), Duration.between(plan.start, plan.end))
    }

    @Test
    fun `given a null success then the window is the cap`() {
        val plan =
            ResyncPlan.window(lastSuccessAt = null, now = now, historyGranted = true, capDays = 365)

        assertEquals(Duration.ofDays(365), Duration.between(plan.start, plan.end))
    }

    @Test
    fun `given a huge success gap then the cap wins`() {
        val plan =
            ResyncPlan.window(
                lastSuccessAt = now.minus(Duration.ofDays(900)),
                now = now,
                historyGranted = true,
                capDays = 365,
            )

        assertEquals(Duration.ofDays(365), Duration.between(plan.start, plan.end))
    }

    @Test
    fun `given a plan then every local date between start and end is dirty`() {
        val plan =
            ResyncPlan.window(
                lastSuccessAt = null,
                now = now,
                historyGranted = true,
                capDays = 3,
            )

        val days = plan.dirtyDays(java.time.ZoneOffset.UTC)

        // 3 days back from 15 Dec touches 12, 13, 14 and 15: the window is inclusive at both ends.
        assertEquals(
            setOf(
                LocalDate.of(2026, 12, 12),
                LocalDate.of(2026, 12, 13),
                LocalDate.of(2026, 12, 14),
                LocalDate.of(2026, 12, 15),
            ),
            days,
        )
    }
}
