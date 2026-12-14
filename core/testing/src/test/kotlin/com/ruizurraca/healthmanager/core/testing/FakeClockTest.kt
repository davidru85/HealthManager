package com.ruizurraca.healthmanager.core.testing

import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeClockTest {
    @Test
    fun `given a fake clock when advancing by a duration then only the instant moves`() {
        val clock = FakeClock()
        val start = clock.instant()

        clock.advanceBy(Duration.ofHours(3))

        assertEquals(start.plus(Duration.ofHours(3)), clock.instant())
        assertEquals(start, Instant.parse("2026-12-15T12:00:00Z"))
    }
}
