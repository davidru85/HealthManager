package com.ruizurraca.healthmanager.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.ruizurraca.healthmanager.data.health.HealthConnectDataSource
import com.ruizurraca.healthmanager.domain.repository.SyncMetadataRepository
import com.ruizurraca.healthmanager.domain.usecase.GetHealthDataUseCase
import com.ruizurraca.healthmanager.domain.usecase.SyncHealthDataUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val getHealthDataUseCase: GetHealthDataUseCase = mockk(relaxed = true)
    private val syncHealthDataUseCase: SyncHealthDataUseCase = mockk(relaxed = true)
    private val syncMetadataRepository: SyncMetadataRepository = mockk(relaxed = true)
    private val healthConnectDataSource: HealthConnectDataSource = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { syncMetadataRepository.getSyncMetadataFlow(any()) } returns flowOf(null)
        every { getHealthDataUseCase.getSteps() } returns flowOf(emptyList())
        every { getHealthDataUseCase.getWeight() } returns flowOf(emptyList())
        coEvery { healthConnectDataSource.hasHistoryPermission() } returns true
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(category: String) = DetailViewModel(
        SavedStateHandle(mapOf("category" to category)),
        getHealthDataUseCase,
        syncHealthDataUseCase,
        syncMetadataRepository,
        healthConnectDataSource
    )

    @Test
    fun missingCategoryThrows() {
        assertThrows(IllegalArgumentException::class.java) {
            DetailViewModel(SavedStateHandle(), getHealthDataUseCase, syncHealthDataUseCase, syncMetadataRepository, healthConnectDataSource)
        }
    }

    @Test
    fun stepsCategorySelectsStepsFlow() {
        viewModel("steps")
        testDispatcher.scheduler.advanceUntilIdle()

        verify { getHealthDataUseCase.getSteps() }
        verify(exactly = 0) { getHealthDataUseCase.getWeight() }
    }

    @Test
    fun initTriggersSyncForCategory() {
        viewModel("steps")
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify { syncHealthDataUseCase.syncCategory("steps", hasHistoryPermission = true) }
    }
}
