package com.ruizurraca.healthmanager.core.testing

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class RecordBuildersTest {
    @Test
    fun `given default steps builder when reading the interval then it spans ten to eleven on day 13`() {
        val record = aStepsRecord()

        assertEquals(Instant.parse("2026-12-13T10:00:00Z"), record.startTime)
        assertEquals(Instant.parse("2026-12-13T11:00:00Z"), record.endTime)
        assertEquals(1000L, record.count)
        assertEquals("steps-13-10", record.id)
    }

    @Test
    fun `given a sleep builder waking on day 15 when reading the interval then it starts on day 14 at 23-30`() {
        val record = aSleepRecord(wakeDay = 15, startHour = 23, endHour = 7)

        assertEquals(Instant.parse("2026-12-14T23:30:00Z"), record.startTime)
        assertEquals(Instant.parse("2026-12-15T07:15:00Z"), record.endTime)
    }

    @Test
    fun `given a heart rate builder when reading the samples then each pair maps to a minute of the day`() {
        val record = aHeartRateRecord(day = 15, startHour = 10, samples = listOf(0 to 60, 1 to 62))

        assertEquals(Instant.parse("2026-12-15T10:00:00Z"), record.samples[0].time)
        assertEquals(Instant.parse("2026-12-15T10:01:00Z"), record.samples[1].time)
        assertEquals(62, record.samples[1].bpm)
    }

    @Test
    fun `given a calories builder when reading the kind then total and active ids differ`() {
        val total = aCaloriesRecord()
        val active = aCaloriesRecord(kind = TestCaloriesKind.ACTIVE)

        assertEquals("calories-13-10-TOTAL", total.id)
        assertEquals("calories-13-10-ACTIVE", active.id)
    }
}
