package com.ruizurraca.healthmanager.core.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

class DayAssignerTest {
    private val madrid = ZoneId.of("Europe/Madrid")

    @Test
    fun `given offset plus nine when instant is 2026-12-12T16-30Z then local date is 13th`() {
        val assigner = DayAssigner { ZoneId.of("UTC") }

        assertEquals(LocalDate.of(2026, 12, 13), assigner.localDate(Instant.parse("2026-12-12T16:30:00Z"), 32_400))
    }

    @Test
    fun `given null offset and Madrid zone when instant is 23-30 UTC in winter then date is next day`() {
        val assigner = DayAssigner { madrid }

        assertEquals(LocalDate.of(2026, 12, 14), assigner.localDate(Instant.parse("2026-12-13T23:30:00Z"), null))
    }

    @Test
    fun `given null offset and Madrid zone on the DST end day when asking each hour then date never skips or repeats`() {
        val assigner = DayAssigner { madrid }
        val start = Instant.parse("2026-10-24T22:00:00Z")

        val dates = (0 until 26).map { assigner.localDate(start.plusSeconds(it * 3600L), null) }

        assertEquals(listOf(LocalDate.of(2026, 10, 25), LocalDate.of(2026, 10, 26)), dates.distinct())
    }

    @Test
    fun `given null offset and Madrid zone on the DST start day when asking each hour then 23 distinct hours map to one date`() {
        val assigner = DayAssigner { madrid }
        val start = Instant.parse("2026-03-28T23:00:00Z")

        val dates = (0 until 23).map { assigner.localDate(start.plusSeconds(it * 3600L), null) }

        assertEquals(listOf(LocalDate.of(2026, 3, 29)), dates.distinct())
    }

    @Test
    fun `given a record crossing midnight when computing days spanned then both days are returned`() {
        val assigner = DayAssigner { ZoneId.of("UTC") }

        val span = assigner.daysSpanned(Instant.parse("2026-12-13T22:00:00Z"), 0, Instant.parse("2026-12-14T02:00:00Z"), 0)

        assertEquals(LocalDate.of(2026, 12, 13)..LocalDate.of(2026, 12, 14), span)
    }

    @Test
    fun `given a record ending exactly at local midnight when computing days spanned then the next day is excluded`() {
        val assigner = DayAssigner { ZoneId.of("UTC") }

        val span = assigner.daysSpanned(Instant.parse("2026-12-13T22:00:00Z"), 0, Instant.parse("2026-12-14T00:00:00Z"), 0)

        assertEquals(LocalDate.of(2026, 12, 13)..LocalDate.of(2026, 12, 13), span)
    }

    @Test
    fun `given an instantaneous record when computing days spanned then a single day is returned`() {
        val assigner = DayAssigner { ZoneId.of("UTC") }
        val instant = Instant.parse("2026-12-15T08:00:00Z")

        val day = LocalDate.of(2026, 12, 15)

        assertEquals(day..day, assigner.daysSpanned(instant, 0, instant, 0))
    }

    @Test
    fun `given a sleep ending at 07-15 local when computing wake date then it is that day`() {
        val assigner = DayAssigner { ZoneId.of("UTC") }

        assertEquals(LocalDate.of(2026, 12, 15), assigner.wakeDate(Instant.parse("2026-12-15T07:15:00Z"), 0))
    }

    @Test
    fun `given a sleep ending exactly at midnight when computing wake date then it is the day starting at midnight`() {
        val assigner = DayAssigner { ZoneId.of("UTC") }

        assertEquals(LocalDate.of(2026, 12, 15), assigner.wakeDate(Instant.parse("2026-12-15T00:00:00Z"), 0))
    }

    @Test
    fun `given device zone changes between calls when asking with null offset then the new zone is used`() {
        var zone = ZoneId.of("UTC")
        val assigner = DayAssigner { zone }
        val instant = Instant.parse("2026-12-15T23:30:00Z")

        val first = assigner.localDate(instant, null)
        zone = madrid
        val second = assigner.localDate(instant, null)

        assertEquals(LocalDate.of(2026, 12, 15), first)
        assertEquals(LocalDate.of(2026, 12, 16), second)
    }

    @Test
    fun `given an offset and a different device zone when asking then the offset wins`() {
        val assigner = DayAssigner { madrid }

        assertEquals(LocalDate.of(2026, 12, 12), assigner.localDate(Instant.parse("2026-12-12T23:30:00Z"), -28_800))
    }
}
