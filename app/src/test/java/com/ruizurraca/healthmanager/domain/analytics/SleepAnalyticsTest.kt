package com.ruizurraca.healthmanager.domain.analytics

import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.model.HealthRecord.SleepStageType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class SleepAnalyticsTest {

    private val zone = ZoneId.of("UTC")

    private fun stage(type: SleepStageType, minutes: Long) = HealthRecord.SleepStage(
        type = type,
        startTime = Instant.parse("2026-05-10T23:00:00Z"),
        endTime = Instant.parse("2026-05-10T23:00:00Z").plusSeconds(minutes * 60),
        durationMinutes = minutes
    )

    private fun sleep(id: String, start: String, end: String, minutes: Long) = HealthRecord.Sleep(
        id = id,
        lastModifiedTime = Instant.parse(end),
        packageName = "pkg",
        startTime = Instant.parse(start),
        endTime = Instant.parse(end),
        durationMinutes = minutes
    )

    @Test
    fun phaseDurationsAggregatesByTypeAndOrders() {
        val stages = listOf(
            stage(SleepStageType.LIGHT, 120),
            stage(SleepStageType.DEEP, 60),
            stage(SleepStageType.LIGHT, 60),
            stage(SleepStageType.REM, 30),
            stage(SleepStageType.AWAKE, 30)
        )

        val slices = SleepAnalytics.phaseDurations(stages)

        // Total = 300. Order should follow displayOrder: AWAKE, REM, LIGHT, DEEP.
        assertEquals(listOf(SleepStageType.AWAKE, SleepStageType.REM, SleepStageType.LIGHT, SleepStageType.DEEP), slices.map { it.type })
        assertEquals(180L, slices.first { it.type == SleepStageType.LIGHT }.minutes)
        assertEquals(0.6f, slices.first { it.type == SleepStageType.LIGHT }.fraction, 0.0001f)
    }

    @Test
    fun fractionsSumToOne() {
        val stages = listOf(
            stage(SleepStageType.LIGHT, 200),
            stage(SleepStageType.DEEP, 100),
            stage(SleepStageType.REM, 100)
        )

        val total = SleepAnalytics.phaseDurations(stages).map { it.fraction }.sum()

        assertEquals(1.0f, total, 0.0001f)
    }

    @Test
    fun emptyStagesReturnEmptySlices() {
        assertTrue(SleepAnalytics.phaseDurations(emptyList()).isEmpty())
        assertEquals(0L, SleepAnalytics.totalStageMinutes(emptyList()))
    }

    @Test
    fun zeroDurationStagesAreIgnored() {
        val stages = listOf(
            stage(SleepStageType.LIGHT, 0),
            stage(SleepStageType.DEEP, 90)
        )

        val slices = SleepAnalytics.phaseDurations(stages)

        assertEquals(1, slices.size)
        assertEquals(SleepStageType.DEEP, slices.first().type)
    }

    @Test
    fun dailyDurationsReturnsSevenDaysOldestFirstEndingToday() {
        val today = LocalDate.of(2026, 5, 12)

        val result = SleepAnalytics.dailyDurations(emptyList(), zone, today = today, days = 7)

        assertEquals(7, result.size)
        assertEquals(LocalDate.of(2026, 5, 6), result.first().date)
        assertEquals(today, result.last().date)
        assertTrue(result.all { it.totalMinutes == 0L })
        assertFalse(result.last().hasData)
    }

    @Test
    fun dailyDurationsAttributesSessionToWakeUpDayAndSums() {
        // Two sessions ending on the 12th (a nap + the night that started the 11th).
        val sessions = listOf(
            sleep("a", "2026-05-11T23:00:00Z", "2026-05-12T07:00:00Z", 480),
            sleep("b", "2026-05-12T14:00:00Z", "2026-05-12T14:30:00Z", 30)
        )

        val result = SleepAnalytics.dailyDurations(sessions, zone, today = LocalDate.of(2026, 5, 12), days = 7)

        assertEquals(510L, result.last { it.date == LocalDate.of(2026, 5, 12) }.totalMinutes)
    }

    @Test
    fun dailyDurationsIgnoresSessionsOutsideWindow() {
        val sessions = listOf(
            // Wakes on the 4th -> outside the 6th..12th window.
            sleep("old", "2026-05-03T23:00:00Z", "2026-05-04T07:00:00Z", 480),
            sleep("recent", "2026-05-09T23:00:00Z", "2026-05-10T06:00:00Z", 420)
        )

        val result = SleepAnalytics.dailyDurations(sessions, zone, today = LocalDate.of(2026, 5, 12), days = 7)

        assertEquals(420L, result.first { it.date == LocalDate.of(2026, 5, 10) }.totalMinutes)
        assertEquals(420L, result.sumOf { it.totalMinutes })
    }
}
