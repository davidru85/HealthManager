package com.ruizurraca.healthmanager.domain.usecase

import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.repository.HealthRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class GetHealthDataUseCaseTest {

    private val healthRepository: HealthRepository = mockk()
    private val useCase = GetHealthDataUseCase(healthRepository)

    @Test
    fun getStepsDelegatesToRepositoryFlow() = runTest {
        val t = Instant.parse("2026-05-15T10:00:00Z")
        val steps = listOf(HealthRecord.Steps("id", t, "pkg", t, t, 100))
        every { healthRepository.getStepsRecordsFlow() } returns flowOf(steps)

        val emitted = useCase.getSteps().first()

        assertEquals(steps, emitted)
        verify { healthRepository.getStepsRecordsFlow() }
    }

    @Test
    fun getWeightDelegatesToRepositoryFlow() = runTest {
        every { healthRepository.getWeightRecordsFlow() } returns flowOf(emptyList())

        assertEquals(emptyList<HealthRecord.Weight>(), useCase.getWeight().first())
        verify { healthRepository.getWeightRecordsFlow() }
    }
}
