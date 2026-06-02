package com.ruizurraca.healthmanager.domain.analytics

import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.model.HealthRecord.SleepStageType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class SleepAnalyticsTest {

    private fun stage(type: SleepStageType, minutes: Long) = HealthRecord.SleepStage(
        type = type,
        startTime = Instant.parse("2026-05-10T23:00:00Z"),
        endTime = Instant.parse("2026-05-10T23:00:00Z").plusSeconds(minutes * 60),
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
}
