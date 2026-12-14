package com.ruizurraca.healthmanager.core.domain.sync

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.test.Test
import kotlin.test.assertEquals

class DayRangesTest {
    private fun day(n: Int): LocalDate = LocalDate.of(2026, 12, n)

    @Test
    fun `given no days then no groups`() {
        assertEquals(emptyList<ClosedRange<LocalDate>>(), groupContiguousDays(emptyList(), maxLength = 31))
    }

    @Test
    fun `given a single day then one group of one`() {
        assertEquals(listOf(day(1)..day(1)), groupContiguousDays(listOf(day(1)), maxLength = 31))
    }

    @Test
    fun `given gaps then each run becomes its own group`() {
        val groups = groupContiguousDays(listOf(day(1), day(2), day(3), day(5), day(6)), maxLength = 31)

        assertEquals(listOf(day(1)..day(3), day(5)..day(6)), groups)
    }

    @Test
    fun `given forty days then groups are capped at the maximum length`() {
        val days = (0 until 40).map { day(1).plusDays(it.toLong()) }

        val groups = groupContiguousDays(days, maxLength = 31)

        val first = groups.first()
        val firstLength =
            java.time.temporal.ChronoUnit.DAYS
                .between(first.start, first.endInclusive) + 1

        assertEquals(31L, firstLength)
        assertEquals(2, groups.size)
    }

    @Test
    fun `given unsorted duplicates then they are normalised`() {
        val groups = groupContiguousDays(listOf(day(3), day(1), day(2), day(2)), maxLength = 31)

        assertEquals(listOf(day(1)..day(3)), groups)
    }

    @Test
    fun `given a month boundary then the run continues across it`() {
        val groups = groupContiguousDays(listOf(LocalDate.of(2026, 11, 30), day(1)), maxLength = 31)

        assertEquals(listOf(LocalDate.of(2026, 11, 30)..day(1)), groups)
    }
}
