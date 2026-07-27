package com.ruizurraca.healthmanager.domain.analytics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class AggregationWindowsTest {

    private val zone = ZoneId.of("UTC")

    @Test
    fun affectedDatesReturnsSingleDayForRecordInsideOneDay() {
        val dates = AggregationWindows.affectedDates(
            Instant.parse("2026-05-10T08:00:00Z"),
            Instant.parse("2026-05-10T09:00:00Z"),
            zone
        )

        assertEquals(setOf(LocalDate.of(2026, 5, 10)), dates)
    }

    @Test
    fun affectedDatesSpansBothDaysForRecordStraddlingMidnight() {
        val dates = AggregationWindows.affectedDates(
            Instant.parse("2026-05-10T23:30:00Z"),
            Instant.parse("2026-05-11T00:30:00Z"),
            zone
        )

        assertEquals(setOf(LocalDate.of(2026, 5, 10), LocalDate.of(2026, 5, 11)), dates)
    }

    @Test
    fun affectedDatesTreatsEndAtExactMidnightAsExclusive() {
        // The off-by-one that would otherwise make every deletion refresh an innocent day.
        val dates = AggregationWindows.affectedDates(
            Instant.parse("2026-05-10T23:00:00Z"),
            Instant.parse("2026-05-11T00:00:00Z"),
            zone
        )

        assertEquals(setOf(LocalDate.of(2026, 5, 10)), dates)
    }

    @Test
    fun affectedDatesHandlesZeroDurationRecord() {
        val instant = Instant.parse("2026-05-10T08:00:00Z")

        val dates = AggregationWindows.affectedDates(instant, instant, zone)

        assertEquals(setOf(LocalDate.of(2026, 5, 10)), dates)
    }

    @Test
    fun affectedDatesUsesTheGivenZoneNotUtc() {
        // 23:30 UTC on the 10th is already 01:30 on the 11th in Madrid (UTC+2 in May).
        val dates = AggregationWindows.affectedDates(
            Instant.parse("2026-05-10T23:30:00Z"),
            Instant.parse("2026-05-10T23:45:00Z"),
            ZoneId.of("Europe/Madrid")
        )

        assertEquals(setOf(LocalDate.of(2026, 5, 11)), dates)
    }

    @Test
    fun chunkCoversTheWholeRangeContiguouslyWithoutOverlap() {
        val start = LocalDate.of(2024, 8, 1)
        val endExclusive = start.plusDays(730)

        val ranges = AggregationWindows.chunk(start, endExclusive, 32L)

        assertEquals(23, ranges.size)
        assertEquals(start, ranges.first().start)
        assertEquals(endExclusive.minusDays(1), ranges.last().endInclusive)
        ranges.zipWithNext { previous, next ->
            assertEquals(previous.endInclusive.plusDays(1), next.start)
        }
        ranges.forEach { assertTrue(!it.endInclusive.isBefore(it.start)) }
        val coveredDays = ranges.sumOf {
            AggregationWindows.datesBetween(it.start, it.endInclusive).size.toLong()
        }
        assertEquals(730L, coveredDays)
    }

    @Test
    fun chunkTruncatesTheFinalRangeToTheRequestedEnd() {
        val start = LocalDate.of(2026, 5, 1)

        val ranges = AggregationWindows.chunk(start, start.plusDays(5), 32L)

        assertEquals(1, ranges.size)
        assertEquals(start, ranges.single().start)
        assertEquals(start.plusDays(4), ranges.single().endInclusive)
    }

    @Test
    fun chunkReturnsNothingForAnEmptyRange() {
        val start = LocalDate.of(2026, 5, 1)

        assertTrue(AggregationWindows.chunk(start, start, 32L).isEmpty())
    }

    @Test
    fun datesBetweenIsInclusiveAndEmptyWhenReversed() {
        val start = LocalDate.of(2026, 5, 10)

        assertEquals(3, AggregationWindows.datesBetween(start, start.plusDays(2)).size)
        assertEquals(listOf(start), AggregationWindows.datesBetween(start, start))
        assertTrue(AggregationWindows.datesBetween(start, start.minusDays(1)).isEmpty())
    }
}
