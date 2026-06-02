package com.ruizurraca.healthmanager.domain.analytics

import com.ruizurraca.healthmanager.domain.model.HealthRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class StepsAnalyticsTest {

    private val zone = ZoneId.of("UTC")

    private fun steps(id: String, start: String, end: String, count: Long) = HealthRecord.Steps(
        id = id,
        lastModifiedTime = Instant.parse(start),
        packageName = "pkg",
        startTime = Instant.parse(start),
        endTime = Instant.parse(end),
        count = count
    )

    @Test
    fun groupByDaySumsAndSortsDescending() {
        val records = listOf(
            steps("a", "2026-05-10T08:00:00Z", "2026-05-10T09:00:00Z", 100),
            steps("b", "2026-05-10T18:00:00Z", "2026-05-10T19:00:00Z", 250),
            steps("c", "2026-05-12T08:00:00Z", "2026-05-12T09:00:00Z", 500)
        )

        val summaries = StepsAnalytics.groupByDay(
            records, zone, today = LocalDate.of(2026, 5, 12), includeToday = true
        )

        assertEquals(LocalDate.of(2026, 5, 12), summaries[0].date)
        assertEquals(500L, summaries[0].totalSteps)
        assertEquals(LocalDate.of(2026, 5, 10), summaries[1].date)
        assertEquals(350L, summaries[1].totalSteps)
    }

    @Test
    fun groupByDayInjectsZeroTodayWhenMissing() {
        val records = listOf(
            steps("a", "2026-05-10T08:00:00Z", "2026-05-10T09:00:00Z", 100)
        )
        val today = LocalDate.of(2026, 5, 12)

        val summaries = StepsAnalytics.groupByDay(records, zone, today = today, includeToday = true)

        assertEquals(today, summaries.first().date)
        assertEquals(0L, summaries.first().totalSteps)
        assertTrue(summaries.first().records.isEmpty())
    }

    @Test
    fun hourlyBucketsAssignsCountToStartHour() {
        val records = listOf(
            steps("a", "2026-05-10T08:15:00Z", "2026-05-10T08:45:00Z", 120),
            steps("b", "2026-05-10T22:00:00Z", "2026-05-10T22:30:00Z", 80)
        )

        val buckets = StepsAnalytics.hourlyBuckets(records, LocalDate.of(2026, 5, 10), zone)

        assertEquals(120L, buckets[8])
        assertEquals(80L, buckets[22])
        assertEquals(200L, buckets.sum())
    }

    @Test
    fun hourlyBucketsSplitsMultiHourRecordProportionallyPreservingTotal() {
        // 09:00 -> 11:00, 2 hours, 200 steps -> 100 per hour.
        val records = listOf(
            steps("a", "2026-05-10T09:00:00Z", "2026-05-10T11:00:00Z", 200)
        )

        val buckets = StepsAnalytics.hourlyBuckets(records, LocalDate.of(2026, 5, 10), zone)

        assertEquals(100L, buckets[9])
        assertEquals(100L, buckets[10])
        assertEquals(200L, buckets.sum())
    }

    @Test
    fun hourlyBucketsClipsRecordsOutsideTheDay() {
        val records = listOf(
            steps("a", "2026-05-09T23:00:00Z", "2026-05-10T01:00:00Z", 200)
        )

        val buckets = StepsAnalytics.hourlyBuckets(records, LocalDate.of(2026, 5, 10), zone)

        // Only the 00:00-01:00 portion (half) falls within the queried day.
        assertEquals(100L, buckets[0])
        assertEquals(100L, buckets.sum())
    }

    @Test
    fun cumulativeProducesRunningTotalReachingDayTotal() {
        val hourly = LongArray(24)
        hourly[8] = 100
        hourly[12] = 50
        hourly[20] = 350

        val cumulative = StepsAnalytics.cumulative(hourly)

        assertEquals(100L, cumulative[8])
        assertEquals(150L, cumulative[12])
        assertEquals(500L, cumulative[23])
    }
}
