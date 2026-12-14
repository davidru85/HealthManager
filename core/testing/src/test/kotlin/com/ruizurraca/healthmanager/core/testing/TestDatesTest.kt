package com.ruizurraca.healthmanager.core.testing

import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

class TestDatesTest {
    @Test
    fun `given day 13 when atDay with Tokyo zone at 08 hours then instant equals 2026-12-12T23-00Z`() {
        val instant = TestDates.atDay(13, hour = 8, zone = ZoneId.of("Asia/Tokyo"))

        assertEquals(Instant.parse("2026-12-12T23:00:00Z"), instant)
    }

    @Test
    fun `given the fixed dates when reading today and now then they are 15 December 2026`() {
        assertEquals("2026-12-15", TestDates.TODAY.toString())
        assertEquals(Instant.parse("2026-12-15T12:00:00Z"), TestDates.NOW)
    }

    @Test
    fun `given day 13 when atDay without overrides then it is noon UTC`() {
        assertEquals(Instant.parse("2026-12-13T12:00:00Z"), TestDates.atDay(13))
    }
}
