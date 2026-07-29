package com.ruizurraca.healthmanager.domain.usecase

import com.ruizurraca.healthmanager.domain.model.AiAnalysisRequest
import com.ruizurraca.healthmanager.domain.model.AiAnalysisResponse
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.repository.AiAnalysisProvider
import com.ruizurraca.healthmanager.domain.repository.AiChoice
import com.ruizurraca.healthmanager.domain.repository.HealthRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.temporal.ChronoUnit

class RequestAiAnalysisUseCaseTest {

    private val healthRepository: HealthRepository = mockk(relaxed = true)
    private val aiAnalysisProvider: AiAnalysisProvider = mockk()

    private val useCase = RequestAiAnalysisUseCase(healthRepository, aiAnalysisProvider)

    private val day = Instant.parse("2026-05-15T10:00:00Z")
    private val response = AiAnalysisResponse("report_1", "2026-05-16T00:00:00Z", "# Report")

    private fun heartRateRecord(vararg samples: HealthRecord.HeartRateSample): HealthRecord.HeartRate {
        val bpms = samples.map { it.bpm }
        return HealthRecord.HeartRate(
            id = "hr1",
            lastModifiedTime = samples.first().time,
            packageName = "pkg",
            startTime = samples.first().time,
            endTime = samples.last().time,
            minBpm = bpms.min(),
            maxBpm = bpms.max(),
            avgBpm = bpms.average().toInt(),
            samples = samples.toList()
        )
    }

    @Test
    fun executeWithoutCategoryAggregatesAllMetricsOverThreeMonths() = runTest {
        coEvery { healthRepository.getStepsRecords(any(), any()) } returns listOf(
            HealthRecord.Steps("s1", day, "pkg", day, day.plusSeconds(60), 100),
            HealthRecord.Steps("s2", day, "pkg", day, day.plusSeconds(60), 50)
        )
        coEvery { healthRepository.getWeightRecords(any(), any()) } returns listOf(
            HealthRecord.Weight("w1", day, "pkg", day, 80.5)
        )
        coEvery { healthRepository.getHeartRateRecords(any(), any()) } returns listOf(
            HealthRecord.HeartRate("h1", day, "pkg", day, day.plusSeconds(60), 50, 90, 60, emptyList())
        )
        coEvery { healthRepository.getSleepRecords(any(), any()) } returns listOf(
            HealthRecord.Sleep("sl1", day, "pkg", day, day.plusSeconds(60), 420)
        )
        coEvery { healthRepository.getCaloriesRecords(any(), any()) } returns listOf(
            HealthRecord.Calories("c1", day, "pkg", day, day, 300.0, HealthRecord.Calories.CalorieType.ACTIVE),
            HealthRecord.Calories("c2", day, "pkg", day, day, 1500.0, HealthRecord.Calories.CalorieType.BASAL)
        )
        coEvery { healthRepository.getExerciseRecords(any(), any()) } returns listOf(
            HealthRecord.ExerciseActivity("e1", day, "pkg", day, day.plus(1, ChronoUnit.HOURS), "Running", null, null)
        )

        val slot = slot<AiAnalysisRequest>()
        coEvery { aiAnalysisProvider.analyzeHealthData(capture(slot), any()) } returns response

        val result = useCase.execute("user_1", category = null)

        assertTrue(result.isSuccess)
        val metrics = slot.captured.metrics
        assertEquals(1, metrics.steps.size)
        assertEquals(150, metrics.steps.first().totalCount)
        assertEquals("2026-05-15", metrics.steps.first().date)
        assertEquals(80.5, metrics.weight.first().weightKg, 0.0)
        assertEquals(60, metrics.heartRateSummary.first().avgBpm)
        assertEquals(90, metrics.heartRateSummary.first().maxBpm)
        assertEquals(50, metrics.heartRateSummary.first().minBpm)
        assertEquals(420, metrics.sleep.first().durationMinutes)
        assertEquals(300, metrics.calories.first().activeKcal)
        assertEquals(1500, metrics.calories.first().basalKcal)
        assertEquals(60, metrics.activities.first().durationMinutes)
        assertEquals("Running", metrics.activities.first().type)

        val start = Instant.parse(slot.captured.syncRange.startIso)
        val end = Instant.parse(slot.captured.syncRange.endIso)
        assertEquals(90, ChronoUnit.DAYS.between(start, end))
    }

    @Test
    fun executeWithCategoryOnlyPopulatesThatMetricOverAllAvailableData() = runTest {
        coEvery { healthRepository.getStepsRecords(any(), any()) } returns listOf(
            HealthRecord.Steps("s1", day, "pkg", day, day.plusSeconds(60), 200)
        )

        val slot = slot<AiAnalysisRequest>()
        coEvery { aiAnalysisProvider.analyzeHealthData(capture(slot), any()) } returns response

        val result = useCase.execute("user_1", category = "steps")

        assertTrue(result.isSuccess)
        val metrics = slot.captured.metrics
        assertEquals(1, metrics.steps.size)
        assertTrue(metrics.weight.isEmpty())
        assertTrue(metrics.sleep.isEmpty())
        assertTrue(metrics.activities.isEmpty())
        coVerify(exactly = 0) { healthRepository.getWeightRecords(any(), any()) }

        val start = Instant.parse(slot.captured.syncRange.startIso)
        assertEquals(Instant.EPOCH, start)
    }

    @Test
    fun executeWithActivityIdFiltersToSingleActivity() = runTest {
        coEvery { healthRepository.getExerciseRecords(any(), any()) } returns listOf(
            HealthRecord.ExerciseActivity("e1", day, "pkg", day, day.plus(1, ChronoUnit.HOURS), "Running", null, null),
            HealthRecord.ExerciseActivity("e2", day, "pkg", day, day.plus(30, ChronoUnit.MINUTES), "Walking", "Paseo", "Tranquilo")
        )

        val slot = slot<AiAnalysisRequest>()
        coEvery { aiAnalysisProvider.analyzeHealthData(capture(slot), any()) } returns response

        val result = useCase.execute("user_1", category = "activity", activityId = "e2")

        assertTrue(result.isSuccess)
        val metrics = slot.captured.metrics
        assertEquals(1, metrics.activities.size)
        assertEquals("Walking", metrics.activities.first().type)
        assertEquals(30, metrics.activities.first().durationMinutes)
        assertEquals("Paseo", metrics.activities.first().title)
        assertEquals("Tranquilo", metrics.activities.first().notes)
        assertTrue(metrics.steps.isEmpty())
    }

    @Test
    fun executeWithActivityIdAttachesTheSessionHeartRateWindow() = runTest {
        val activityEnd = day.plus(1, ChronoUnit.HOURS)
        coEvery { healthRepository.getExerciseRecords(any(), any()) } returns listOf(
            HealthRecord.ExerciseActivity("e1", day, "pkg", day, activityEnd, "Running", null, null)
        )
        coEvery { healthRepository.getHeartRateRecords(day, activityEnd) } returns listOf(
            heartRateRecord(
                HealthRecord.HeartRateSample(day.plus(5, ChronoUnit.MINUTES), 110),
                HealthRecord.HeartRateSample(day.plus(30, ChronoUnit.MINUTES), 160),
                HealthRecord.HeartRateSample(day.plus(55, ChronoUnit.MINUTES), 120)
            )
        )

        val slot = slot<AiAnalysisRequest>()
        coEvery { aiAnalysisProvider.analyzeHealthData(capture(slot), any()) } returns response

        val result = useCase.execute("user_1", category = "activity", activityId = "e1")

        assertTrue(result.isSuccess)
        val heartRate = slot.captured.metrics.activities.first().heartRate!!
        assertEquals(130, heartRate.avgBpm) // (110 + 160 + 120) / 3
        assertEquals(110, heartRate.minBpm)
        assertEquals(160, heartRate.maxBpm)
        assertEquals(day.plus(30, ChronoUnit.MINUTES).toString(), heartRate.maxBpmTimeIso)
        assertEquals(3, heartRate.sampleCount)
        assertTrue(heartRate.segments.isNotEmpty())
        assertEquals(day.toString(), heartRate.startIso)
        assertEquals(activityEnd.toString(), heartRate.endIso)
    }

    @Test
    fun executeWithSessionIdAttachesTheOvernightHeartRateWindow() = runTest {
        val sessionEnd = day.plus(8, ChronoUnit.HOURS)
        coEvery { healthRepository.getSleepRecords(any(), any()) } returns listOf(
            HealthRecord.Sleep("sl1", day, "pkg", day, sessionEnd, 480)
        )
        coEvery { healthRepository.getHeartRateRecords(day, sessionEnd) } returns listOf(
            heartRateRecord(
                HealthRecord.HeartRateSample(day.plus(30, ChronoUnit.MINUTES), 62),
                HealthRecord.HeartRateSample(day.plus(4, ChronoUnit.HOURS), 48),
                HealthRecord.HeartRateSample(day.plus(7, ChronoUnit.HOURS), 58)
            )
        )

        val slot = slot<AiAnalysisRequest>()
        coEvery { aiAnalysisProvider.analyzeHealthData(capture(slot), any()) } returns response

        val result = useCase.execute("user_1", category = "sleep", sessionId = "sl1")

        assertTrue(result.isSuccess)
        val heartRate = slot.captured.metrics.sleep.first().heartRate!!
        assertEquals(56, heartRate.avgBpm) // (62 + 48 + 58) / 3 = 56
        assertEquals(48, heartRate.minBpm)
        assertEquals(62, heartRate.maxBpm)
        assertEquals(day.plus(4, ChronoUnit.HOURS).toString(), heartRate.minBpmTimeIso)
        assertEquals(3, heartRate.sampleCount)
        assertEquals(3, heartRate.segments.size)
        assertEquals(day.toString(), heartRate.startIso)
        assertEquals(sessionEnd.toString(), heartRate.endIso)
    }

    @Test
    fun executeWithSessionIdLeavesHeartRateNullWhenTheNightHasNoReadings() = runTest {
        coEvery { healthRepository.getSleepRecords(any(), any()) } returns listOf(
            HealthRecord.Sleep("sl1", day, "pkg", day, day.plus(8, ChronoUnit.HOURS), 480)
        )
        coEvery { healthRepository.getHeartRateRecords(any(), any()) } returns emptyList()

        val slot = slot<AiAnalysisRequest>()
        coEvery { aiAnalysisProvider.analyzeHealthData(capture(slot), any()) } returns response

        val result = useCase.execute("user_1", category = "sleep", sessionId = "sl1")

        assertTrue(result.isSuccess)
        assertNull(slot.captured.metrics.sleep.first().heartRate)
    }

    @Test
    fun executeWithoutSessionOrActivityIdDoesNotAttachHeartRateWindows() = runTest {
        coEvery { healthRepository.getSleepRecords(any(), any()) } returns listOf(
            HealthRecord.Sleep("sl1", day, "pkg", day, day.plus(8, ChronoUnit.HOURS), 480)
        )
        coEvery { healthRepository.getExerciseRecords(any(), any()) } returns listOf(
            HealthRecord.ExerciseActivity("e1", day, "pkg", day, day.plus(1, ChronoUnit.HOURS), "Running", null, null)
        )

        val slot = slot<AiAnalysisRequest>()
        coEvery { aiAnalysisProvider.analyzeHealthData(capture(slot), any()) } returns response

        val result = useCase.execute("user_1", category = null)

        assertTrue(result.isSuccess)
        assertNull(slot.captured.metrics.sleep.first().heartRate)
        assertNull(slot.captured.metrics.activities.first().heartRate)
    }

    @Test
    fun executeReturnsFailureWhenProviderThrows() = runTest {
        coEvery { aiAnalysisProvider.analyzeHealthData(any(), any()) } throws RuntimeException("provider down")

        val result = useCase.execute("user_1", category = null)

        assertTrue(result.isFailure)
    }

    @Test
    fun executePassesAiChoiceToProvider() = runTest {
        coEvery { aiAnalysisProvider.analyzeHealthData(any(), any()) } returns response

        val result = useCase.execute("user_1", category = null, aiChoice = AiChoice.LOCAL)

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { aiAnalysisProvider.analyzeHealthData(any(), AiChoice.LOCAL) }
    }

    @Test
    fun executeWithDateQueriesSingleDay() = runTest {
        coEvery { healthRepository.getStepsRecords(any(), any()) } returns listOf(
            HealthRecord.Steps("s1", day, "pkg", day, day.plusSeconds(60), 200)
        )

        val slot = slot<AiAnalysisRequest>()
        coEvery { aiAnalysisProvider.analyzeHealthData(capture(slot), any()) } returns response

        val result = useCase.execute("user_1", category = "steps", date = "2026-05-15")

        assertTrue(result.isSuccess)
        val metrics = slot.captured.metrics
        assertEquals(1, metrics.steps.size)
        // With date parameter, it calculates hourly buckets and sets hourly details.
        // Since day is 2026-05-15T10:00:00Z, it falls into hour 10 in UTC (which is hour 12 in Madrid CET/CEST depending on system default timezone, but hourly buckets uses system timezone)
        // We just verify it populated hourly list of size 24.
        assertEquals(24, metrics.steps.first().hourly?.size)
        assertEquals("2026-05-15", metrics.steps.first().date)

        val start = Instant.parse(slot.captured.syncRange.startIso)
        val end = Instant.parse(slot.captured.syncRange.endIso)
        // verify it is exactly 1 day range
        assertEquals(24, ChronoUnit.HOURS.between(start, end))
    }

    @Test
    fun executeWithSessionIdQueriesSingleSleepSession() = runTest {
        val stages = listOf(
            HealthRecord.SleepStage(HealthRecord.SleepStageType.LIGHT, day, day.plusSeconds(3600), 60)
        )
        coEvery { healthRepository.getSleepRecords(any(), any()) } returns listOf(
            HealthRecord.Sleep("sl1", day, "pkg", day, day.plusSeconds(3600), 60, stages)
        )

        val slot = slot<AiAnalysisRequest>()
        coEvery { aiAnalysisProvider.analyzeHealthData(capture(slot), any()) } returns response

        val result = useCase.execute("user_1", category = "sleep", sessionId = "sl1")

        assertTrue(result.isSuccess)
        val metrics = slot.captured.metrics
        assertEquals(1, metrics.sleep.size)
        assertEquals("sl1", slot.captured.sessionId)
        assertEquals(1, metrics.sleep.first().stages.size)
        assertEquals("LIGHT", metrics.sleep.first().stages.first().type)
        assertEquals(60, metrics.sleep.first().stages.first().durationMinutes)
    }
}
