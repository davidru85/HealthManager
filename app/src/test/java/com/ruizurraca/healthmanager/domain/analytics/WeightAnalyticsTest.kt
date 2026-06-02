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

class WeightAnalyticsTest {

    private val zone = ZoneId.of("UTC")
    private val now = Instant.parse("2026-06-02T12:00:00Z")
    private val delta = 0.0001

    private fun weight(id: String, time: String, kg: Double) = HealthRecord.Weight(
        id = id,
        lastModifiedTime = Instant.parse(time),
        packageName = "pkg",
        time = Instant.parse(time),
        weightKg = kg
    )

    @Test
    fun emptyInputProducesEmptySeries() {
        val series = WeightAnalytics.lastYearSeries(emptyList(), now, zone)

        assertTrue(series.isEmpty)
        assertTrue(series.points.isEmpty())
        assertNull(series.firstKg)
        assertNull(series.latestKg)
        assertNull(series.changeKg)
    }

    @Test
    fun sortsPointsChronologicallyOldestFirst() {
        val records = listOf(
            weight("a", "2026-05-01T08:00:00Z", 80.0),
            weight("b", "2026-01-15T08:00:00Z", 84.0),
            weight("c", "2026-03-10T08:00:00Z", 82.0)
        )

        val series = WeightAnalytics.lastYearSeries(records, now, zone)

        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 15),
                LocalDate.of(2026, 3, 10),
                LocalDate.of(2026, 5, 1)
            ),
            series.points.map { it.date }
        )
        assertFalse(series.isEmpty)
    }

    @Test
    fun averagesMeasurementsOnTheSameDay() {
        val records = listOf(
            weight("a", "2026-05-10T07:00:00Z", 80.0),
            weight("b", "2026-05-10T20:00:00Z", 82.0)
        )

        val series = WeightAnalytics.lastYearSeries(records, now, zone)

        assertEquals(1, series.points.size)
        assertEquals(LocalDate.of(2026, 5, 10), series.points.first().date)
        assertEquals(81.0, series.points.first().weightKg, delta)
    }

    @Test
    fun ignoresRecordsOlderThanTheWindow() {
        val records = listOf(
            // > 365 days before `now` -> excluded.
            weight("old", "2025-05-01T08:00:00Z", 90.0),
            weight("recent", "2026-04-01T08:00:00Z", 78.0)
        )

        val series = WeightAnalytics.lastYearSeries(records, now, zone)

        assertEquals(1, series.points.size)
        assertEquals(LocalDate.of(2026, 4, 1), series.points.first().date)
    }

    @Test
    fun ignoresFutureRecords() {
        val records = listOf(
            weight("future", "2026-07-01T08:00:00Z", 70.0),
            weight("recent", "2026-04-01T08:00:00Z", 78.0)
        )

        val series = WeightAnalytics.lastYearSeries(records, now, zone)

        assertEquals(1, series.points.size)
        assertEquals(LocalDate.of(2026, 4, 1), series.points.first().date)
    }

    @Test
    fun computesMinAndMaxAcrossWindow() {
        val records = listOf(
            weight("a", "2026-02-01T08:00:00Z", 84.5),
            weight("b", "2026-03-01T08:00:00Z", 79.2),
            weight("c", "2026-04-01T08:00:00Z", 81.0)
        )

        val series = WeightAnalytics.lastYearSeries(records, now, zone)

        assertEquals(79.2, series.minKg, delta)
        assertEquals(84.5, series.maxKg, delta)
    }

    @Test
    fun exposesFirstLatestAndNetChange() {
        val records = listOf(
            weight("a", "2026-01-10T08:00:00Z", 85.0),
            weight("b", "2026-05-20T08:00:00Z", 80.0)
        )

        val series = WeightAnalytics.lastYearSeries(records, now, zone)

        assertEquals(85.0, series.firstKg!!, delta)
        assertEquals(80.0, series.latestKg!!, delta)
        assertEquals(-5.0, series.changeKg!!, delta)
    }
}
