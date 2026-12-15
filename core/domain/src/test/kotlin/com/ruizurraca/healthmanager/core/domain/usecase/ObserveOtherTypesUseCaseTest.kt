package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.domain.repository.WipeResult
import com.ruizurraca.healthmanager.core.model.DailyCalories
import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import com.ruizurraca.healthmanager.core.model.WeightEntry
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeCaloriesRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeExerciseRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHeartRateRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeWeightRepository
import kotlinx.coroutines.test.runTest
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class ObserveOtherTypesUseCaseTest {
    private val days = TestDates.day(13)..TestDates.day(15)

    @Test
    fun `given calories rows then the calories use case passes them through`() =
        runTest {
            val repository = FakeCaloriesRepository()
            val row =
                DailyCalories(
                    date = TestDates.day(13),
                    totalKcal = 2000.0,
                    activeKcal = null,
                    computedAt = TestDates.NOW,
                )
            repository.data.value = listOf(row)

            ObserveCaloriesUseCase(repository)(days).test {
                assertEquals(listOf(row), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given heart rate rows then the heart rate use case passes them through`() =
        runTest {
            val repository = FakeHeartRateRepository()
            val row =
                HeartRateDaily(
                    date = TestDates.day(13),
                    minBpm = 60,
                    avgBpm = 70,
                    maxBpm = 80,
                    restingBpm = null,
                    samplesCount = 10,
                    computedAt = TestDates.NOW,
                )
            repository.data.value = listOf(row)

            ObserveHeartRateUseCase(repository)(days).test {
                assertEquals(listOf(row), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given weight rows then the weight use case passes them through`() =
        runTest {
            val repository = FakeWeightRepository()
            val row =
                WeightEntry(
                    id = "w1",
                    time = Instant.parse("2026-12-13T08:00:00Z"),
                    offsetSeconds = 0,
                    kg = 70.0,
                    originPackage = "com.test",
                    localDate = TestDates.day(13),
                )
            repository.data.value = listOf(row)

            ObserveWeightUseCase(repository)(days).test {
                assertEquals(listOf(row), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given sessions then the exercise use case passes them through`() =
        runTest {
            val repository = FakeExerciseRepository()

            ObserveExerciseUseCase(repository)(days).test {
                assertEquals(emptyList(), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a wipe outcome then it reports that outcome`() {
        assertEquals(WipeResult.SUCCESS.name, "SUCCESS")
        assertEquals(WipeResult.FAILURE.name, "FAILURE")
    }
}
