package com.ruizurraca.healthmanager.domain.analytics

import com.ruizurraca.healthmanager.domain.model.HealthRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class HeartRateAnalyticsTest {

    private val zone = ZoneId.of("UTC")

    private fun sample(time: String, bpm: Int) =
        HealthRecord.HeartRateSample(Instant.parse(time), bpm)

    private fun heartRate(id: String, vararg samples: HealthRecord.HeartRateSample): HealthRecord.HeartRate {
        val sorted = samples.sortedBy { it.time }
        val bpms = sorted.map { it.bpm }
        return HealthRecord.HeartRate(
            id = id,
            lastModifiedTime = sorted.first().time,
            packageName = "pkg",
            startTime = sorted.first().time,
            endTime = sorted.last().time,
            minBpm = bpms.min(),
            maxBpm = bpms.max(),
            avgBpm = bpms.average().toInt(),
            samples = sorted
        )
    }

    @Test
    fun groupByDayAggregatesSamplesAndSortsDescending() {
        val records = listOf(
            heartRate(
                "a",
                sample("2026-05-10T08:00:00Z", 60),
                sample("2026-05-10T18:00:00Z", 100)
            ),
            heartRate(
                "b",
                sample("2026-05-12T09:00:00Z", 70),
                sample("2026-05-12T09:30:00Z", 90)
            )
        )

        val summaries = HeartRateAnalytics.groupByDay(
            records, zone, today = LocalDate.of(2026, 5, 12), includeToday = true
        )

        assertEquals(LocalDate.of(2026, 5, 12), summaries[0].date)
        assertEquals(80, summaries[0].avgBpm) // (70 + 90) / 2
        assertEquals(70, summaries[0].minBpm)
        assertEquals(90, summaries[0].maxBpm)
        assertEquals(2, summaries[0].sampleCount)

        assertEquals(LocalDate.of(2026, 5, 10), summaries[1].date)
        assertEquals(80, summaries[1].avgBpm) // (60 + 100) / 2
        assertEquals(60, summaries[1].minBpm)
        assertEquals(100, summaries[1].maxBpm)
    }

    @Test
    fun groupByDayInjectsZeroTodayWhenMissing() {
        val records = listOf(
            heartRate("a", sample("2026-05-10T08:00:00Z", 65))
        )
        val today = LocalDate.of(2026, 5, 12)

        val summaries = HeartRateAnalytics.groupByDay(records, zone, today = today, includeToday = true)

        assertEquals(today, summaries.first().date)
        assertEquals(0, summaries.first().sampleCount)
        assertFalse(summaries.first().hasData)
    }

    @Test
    fun groupByDaySplitsSamplesCrossingMidnightOntoCorrectDays() {
        // A single record whose samples straddle midnight.
        val records = listOf(
            heartRate(
                "a",
                sample("2026-05-10T23:30:00Z", 58),
                sample("2026-05-11T00:30:00Z", 62)
            )
        )

        val summaries = HeartRateAnalytics.groupByDay(
            records, zone, today = LocalDate.of(2026, 5, 11), includeToday = false
        )

        assertEquals(2, summaries.size)
        assertEquals(LocalDate.of(2026, 5, 11), summaries[0].date)
        assertEquals(62, summaries[0].avgBpm)
        assertEquals(LocalDate.of(2026, 5, 10), summaries[1].date)
        assertEquals(58, summaries[1].avgBpm)
    }

    @Test
    fun hourlyBucketsGroupsSamplesByHourWithStats() {
        val records = listOf(
            heartRate(
                "a",
                sample("2026-05-10T08:10:00Z", 60),
                sample("2026-05-10T08:40:00Z", 80),
                sample("2026-05-10T22:00:00Z", 110)
            )
        )

        val buckets = HeartRateAnalytics.hourlyBuckets(records, LocalDate.of(2026, 5, 10), zone)

        assertEquals(listOf(8, 22), buckets.map { it.hour })
        val eight = buckets.first { it.hour == 8 }
        assertEquals(70, eight.avgBpm) // (60 + 80) / 2
        assertEquals(60, eight.minBpm)
        assertEquals(80, eight.maxBpm)
        assertEquals(2, eight.count)
        val twentyTwo = buckets.first { it.hour == 22 }
        assertEquals(110, twentyTwo.avgBpm)
        assertEquals(1, twentyTwo.count)
    }

    @Test
    fun hourlyBucketsIgnoresSamplesFromOtherDays() {
        val records = listOf(
            heartRate(
                "a",
                sample("2026-05-09T23:00:00Z", 55),
                sample("2026-05-10T07:00:00Z", 72),
                sample("2026-05-11T01:00:00Z", 50)
            )
        )

        val buckets = HeartRateAnalytics.hourlyBuckets(records, LocalDate.of(2026, 5, 10), zone)

        assertEquals(listOf(7), buckets.map { it.hour })
        assertEquals(72, buckets.first().avgBpm)
    }

    @Test
    fun daySummaryReturnsNullWhenNoSamplesOnThatDay() {
        val records = listOf(
            heartRate("a", sample("2026-05-10T08:00:00Z", 65))
        )

        assertNull(HeartRateAnalytics.daySummary(records, LocalDate.of(2026, 5, 11), zone))

        val summary = HeartRateAnalytics.daySummary(records, LocalDate.of(2026, 5, 10), zone)
        assertTrue(summary!!.hasData)
        assertEquals(65, summary.avgBpm)
    }
}
