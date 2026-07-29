package com.ruizurraca.healthmanager.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.repository.HealthRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class WeightDetailViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val healthRepository: HealthRepository = mockk()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadDataCorrelatesWeightAndBodyFat() {
        val now = Instant.now()
        val weight = HealthRecord.Weight("w1", now, "pkg", now, 75.0)
        val bodyFat = HealthRecord.BodyFat("f1", now, "pkg", now.plusSeconds(10), 15.0)

        coEvery { healthRepository.getWeightRecords(any(), any()) } returns listOf(weight)
        coEvery { healthRepository.getBodyFatRecords(any(), any()) } returns listOf(bodyFat)

        val savedStateHandle = SavedStateHandle(mapOf("recordId" to "w1"))
        val viewModel = WeightDetailViewModel(savedStateHandle, healthRepository)

        testDispatcher.scheduler.runCurrent()

        val state = viewModel.uiState.value
        assertTrue(state is WeightDetailUiState.Success)
        val success = state as WeightDetailUiState.Success
        assertEquals(weight, success.weight)
        assertEquals(bodyFat, success.bodyFat)
    }
}
