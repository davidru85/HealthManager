package com.ruizurraca.healthmanager.presentation.viewmodel

import com.ruizurraca.healthmanager.data.health.HealthConnectDataSource
import com.ruizurraca.healthmanager.domain.usecase.GetHealthDataUseCase
import com.ruizurraca.healthmanager.domain.usecase.SyncHealthDataUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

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
    fun initChecksPermissionsCorrectly() {
        every { healthConnectDataSource.getClient() } returns null
        
        val viewModel = DashboardViewModel(
            healthConnectDataSource,
            syncHealthDataUseCase,
            getHealthDataUseCase
        )
        
        testDispatcher.scheduler.runCurrent()
        // After the permission check resolves with no client, status is a definite false
        // (not the initial null "still checking" state).
        assertEquals(false, viewModel.hasPermissions.value)
    }
}
