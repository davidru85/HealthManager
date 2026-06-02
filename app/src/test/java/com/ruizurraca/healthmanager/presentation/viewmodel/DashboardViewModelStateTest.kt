package com.ruizurraca.healthmanager.presentation.viewmodel

import com.ruizurraca.healthmanager.data.health.HealthConnectDataSource
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.usecase.GetHealthDataUseCase
import com.ruizurraca.healthmanager.domain.usecase.SyncHealthDataUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelStateTest {

    private val testDispatcher = StandardTestDispatcher()
    private val healthConnectDataSource: HealthConnectDataSource = mockk(relaxed = true)
    private val syncHealthDataUseCase: SyncHealthDataUseCase = mockk(relaxed = true)
    private val getHealthDataUseCase: GetHealthDataUseCase = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { getHealthDataUseCase.getSteps() } returns flowOf(emptyList())
        every { getHealthDataUseCase.getWeight() } returns flowOf(emptyList())
        every { getHealthDataUseCase.getSleep() } returns flowOf(emptyList())
        every { getHealthDataUseCase.getHeartRate() } returns flowOf(emptyList())
        every { getHealthDataUseCase.getCalories() } returns flowOf(emptyList())
        every { getHealthDataUseCase.getExercise() } returns flowOf(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun dashboardStateSumsTodaySteps() = runTest(testDispatcher) {
        val now = Instant.now()
        every { getHealthDataUseCase.getSteps() } returns flowOf(
            listOf(HealthRecord.Steps("s1", now, "pkg", now, now, 500))
        )

        val viewModel = DashboardViewModel(healthConnectDataSource, syncHealthDataUseCase, getHealthDataUseCase)
        val job = launch { viewModel.dashboardState.collect {} }
        advanceUntilIdle()

        assertEquals(500L, viewModel.dashboardState.value.stepsToday)
        assertEquals(0, viewModel.dashboardState.value.exerciseCount)
        job.cancel()
    }
}
