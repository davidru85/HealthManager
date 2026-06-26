package com.ruizurraca.healthmanager.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.usecase.GetHealthDataUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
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
class ActivityDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val getHealthDataUseCase: GetHealthDataUseCase = mockk(relaxed = true)

    private val start = Instant.parse("2026-05-10T08:00:00Z")
    private val end = Instant.parse("2026-05-10T09:30:00Z")

    private val full = HealthRecord.ExerciseActivity(
        id = "e1",
        lastModifiedTime = start,
        packageName = "pkg",
        startTime = start,
        endTime = end,
        exerciseType = "Running",
        title = "Carrera matutina",
        notes = "Ritmo suave"
    )
    private val minimal = HealthRecord.ExerciseActivity(
        id = "e2",
        lastModifiedTime = start,
        packageName = "pkg",
        startTime = start,
        endTime = end,
        exerciseType = "Walking",
        title = null,
        notes = null
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { getHealthDataUseCase.getExercise() } returns flowOf(listOf(full, minimal))
        // state combines exercise + heart rate; without a real emission here the relaxed
        // mock returns a Flow that never emits, so combine never produces and collectors hang.
        every { getHealthDataUseCase.getHeartRate() } returns flowOf(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(activityId: String?) = ActivityDetailViewModel(
        SavedStateHandle(if (activityId != null) mapOf("activityId" to activityId) else emptyMap()),
        getHealthDataUseCase
    )

    @Test
    fun missingActivityIdThrows() {
        assertThrows(IllegalArgumentException::class.java) { viewModel(null) }
    }

    @Test
    fun resolvesActivityByIdAndComputesDuration() = runTest {
        val state = viewModel("e1").state.first { it.activity != null }

        assertEquals(full, state.activity)
        assertEquals(90L, state.durationMinutes)
    }

    @Test
    fun unknownIdYieldsEmptyState() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()
        val state = viewModel("does-not-exist").state.value

        assertNull(state.activity)
        assertEquals(0L, state.durationMinutes)
    }

    @Test
    fun resolvesActivityWithoutOptionalFields() = runTest {
        val state = viewModel("e2").state.first { it.activity != null }

        assertEquals(minimal, state.activity)
        assertNull(state.activity?.title)
        assertNull(state.activity?.notes)
    }
}