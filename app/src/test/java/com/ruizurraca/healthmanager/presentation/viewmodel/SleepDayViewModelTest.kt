package com.ruizurraca.healthmanager.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.usecase.GetHealthDataUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class SleepDayViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val getHealthDataUseCase: GetHealthDataUseCase = mockk(relaxed = true)

    private val baseTime = Instant.parse("2026-05-10T23:00:00Z")

    private val sleepSession = HealthRecord.Sleep(
        id = "s1",
        lastModifiedTime = baseTime,
        packageName = "pkg",
        startTime = baseTime,
        endTime = baseTime.plusSeconds(3600),
        durationMinutes = 60L,
        stages = listOf(
            HealthRecord.SleepStage(
                type = HealthRecord.SleepStageType.LIGHT,
                startTime = baseTime,
                endTime = baseTime.plusSeconds(3600),
                durationMinutes = 60L
            )
        )
    )

    private val heartRateRecord = HealthRecord.HeartRate(
        id = "h1",
        lastModifiedTime = baseTime,
        packageName = "pkg",
        startTime = baseTime.minusSeconds(1800),
        endTime = baseTime.plusSeconds(5400),
        minBpm = 50,
        maxBpm = 80,
        avgBpm = 65,
        samples = listOf(
            // Out of range (before)
            HealthRecord.HeartRateSample(time = baseTime.minusSeconds(10), bpm = 75),
            // In range
            HealthRecord.HeartRateSample(time = baseTime.plusSeconds(600), bpm = 60),
            HealthRecord.HeartRateSample(time = baseTime.plusSeconds(1800), bpm = 62),
            // Out of range (after)
            HealthRecord.HeartRateSample(time = baseTime.plusSeconds(3610), bpm = 80)
        )
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { getHealthDataUseCase.getSleep() } returns flowOf(listOf(sleepSession))
        every { getHealthDataUseCase.getHeartRate() } returns flowOf(listOf(heartRateRecord))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(sessionId: String?) = SleepDayViewModel(
        SavedStateHandle(if (sessionId != null) mapOf("sessionId" to sessionId) else emptyMap()),
        getHealthDataUseCase
    )

    @Test
    fun missingSessionIdThrows() {
        assertThrows(IllegalArgumentException::class.java) { viewModel(null) }
    }

    @Test
    fun resolvesSleepSessionAndHeartRateSamples() = runTest {
        val state = viewModel("s1").state.first { it.session != null }

        assertEquals(sleepSession, state.session)
        assertEquals(60L, state.totalStageMinutes)
        assertEquals(2, state.heartRateSamples.size)
        assertEquals(60, state.heartRateSamples[0].bpm)
        assertEquals(62, state.heartRateSamples[1].bpm)
    }

    @Test
    fun unknownIdYieldsEmptyState() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()
        val state = viewModel("does-not-exist").state.value

        assertNull(state.session)
        assertEquals(0L, state.totalStageMinutes)
        assertEquals(0, state.heartRateSamples.size)
    }
}
