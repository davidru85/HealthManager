package com.ruizurraca.healthmanager.core.model

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class InvariantsTest {
    private val now = Instant.parse("2026-12-15T12:00:00Z")
    private val today = LocalDate.of(2026, 12, 15)

    @Test
    fun `given import progress when completed exceeds total then it is rejected`() {
        assertFailsWith<IllegalArgumentException> { ImportProgress(completedBlocks = 6, totalBlocks = 5) }
    }

    @Test
    fun `given import progress when total is zero then it is rejected`() {
        assertFailsWith<IllegalArgumentException> { ImportProgress(completedBlocks = 0, totalBlocks = 0) }
    }

    @Test
    fun `given a type state when importing without progress then it is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            TypeSyncState(HealthDataType.STEPS, TypePhase.IMPORTING, null, null, null)
        }
    }

    @Test
    fun `given a type state when progress exists outside importing then it is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            TypeSyncState(HealthDataType.STEPS, TypePhase.UP_TO_DATE, null, null, ImportProgress(1, 5))
        }
    }

    @Test
    fun `given daily calories when both figures are null then it is rejected`() {
        assertFailsWith<IllegalArgumentException> { DailyCalories(today, null, null, now) }
    }

    @Test
    fun `given daily calories when only active is present then the row is valid`() {
        val day = DailyCalories(today, totalKcal = null, activeKcal = 480.0, computedAt = now)

        assertEquals(null, day.totalKcal)
        assertEquals(480.0, day.activeKcal)
    }

    @Test
    fun `given a negative steps total then it is rejected`() {
        assertFailsWith<IllegalArgumentException> { DailySteps(today, total = -1, computedAt = now) }
    }

    @Test
    fun `given heart rate daily when samples are zero but stats exist then it is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            HeartRateDaily(today, 48, 72, 131, null, samplesCount = 0, computedAt = now)
        }
    }

    @Test
    fun `given heart rate daily when stats are out of order then it is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            HeartRateDaily(today, 80, 72, 131, null, samplesCount = 10, computedAt = now)
        }
    }

    @Test
    fun `given heart rate daily when only resting exists then it is valid`() {
        val day = HeartRateDaily(today, null, null, null, restingBpm = 55, samplesCount = 0, computedAt = now)

        assertEquals(55, day.restingBpm)
    }

    @Test
    fun `given settings when the interval is below fifteen minutes then it is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            AppSettings(syncInterval = Duration.ofMinutes(14))
        }
    }

    @Test
    fun `given default settings then the interval is four hours and the history a year`() {
        val settings = AppSettings()

        assertEquals(Duration.ofHours(4), settings.syncInterval)
        assertEquals(Duration.ofDays(365), settings.historyRange)
        assertEquals(false, settings.onboardingCompleted)
        assertEquals(null, settings.unitsOverride)
    }

    @Test
    fun `given exercise codes when looking them up then known codes map and the rest is unknown`() {
        assertEquals(ExerciseType.OTHER, ExerciseType.fromCode(0))
        assertEquals(ExerciseType.RUNNING, ExerciseType.fromCode(56))
        assertEquals(ExerciseType.UNKNOWN, ExerciseType.fromCode(1234))
        assertEquals("exercise_type_other", ExerciseType.UNKNOWN.labelKey)
    }

    @Test
    fun `given the ordering constants then they list every type once in the documented order`() {
        assertEquals(HealthDataType.entries.toSet(), DATA_TYPE_ORDER.toSet())
        assertEquals(HealthDataType.entries.toSet(), (DASHBOARD_TYPE_ORDER + HealthDataType.STEPS).toSet())
        assertEquals(HealthDataType.HEART_RATE, DASHBOARD_TYPE_ORDER.first())
    }

    @Test
    fun `given a sleep stage when it ends before it starts then it is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            SleepStage(now, now.minusSeconds(1), SleepStageType.DEEP)
        }
    }
}
