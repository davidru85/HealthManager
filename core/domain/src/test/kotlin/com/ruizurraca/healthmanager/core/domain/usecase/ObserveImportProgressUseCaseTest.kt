package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.ImportProgress
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ObserveImportProgressUseCaseTest {
    private val repository = FakeSyncRepository()
    private val useCase = ObserveImportProgressUseCase(repository)

    private fun state(
        type: HealthDataType,
        phase: TypePhase,
        progress: ImportProgress?,
    ) = TypeSyncState(type, phase, null, null, progress)

    @Test
    fun `given no state then an empty map`() =
        runTest {
            useCase().test {
                assertEquals(emptyMap(), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given 2 of 5 importing then only that type and its progress are returned`() =
        runTest {
            useCase().test {
                awaitItem()
                repository.typeStates.value =
                    mapOf(
                        HealthDataType.STEPS to
                            state(HealthDataType.STEPS, TypePhase.IMPORTING, ImportProgress(2, 5)),
                    )
                assertEquals(mapOf(HealthDataType.STEPS to ImportProgress(2, 5)), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given completed or failed state then no import entry`() =
        runTest {
            useCase().test {
                awaitItem()
                repository.typeStates.value =
                    mapOf(
                        HealthDataType.STEPS to
                            state(HealthDataType.STEPS, TypePhase.IMPORTING, ImportProgress(2, 5)),
                    )
                awaitItem()
                repository.typeStates.value =
                    mapOf(
                        HealthDataType.STEPS to state(HealthDataType.STEPS, TypePhase.UP_TO_DATE, null),
                        HealthDataType.SLEEP to state(HealthDataType.SLEEP, TypePhase.FAILED, null),
                    )
                assertEquals(emptyMap(), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given unrelated state change then no duplicate map emission`() =
        runTest {
            useCase().test {
                awaitItem()
                repository.typeStates.value =
                    mapOf(
                        HealthDataType.STEPS to state(HealthDataType.STEPS, TypePhase.UP_TO_DATE, null),
                    )
                expectNoEvents()
                repository.typeStates.value =
                    mapOf(
                        HealthDataType.STEPS to state(HealthDataType.STEPS, TypePhase.FAILED, null),
                    )
                expectNoEvents()
                cancelAndIgnoreRemainingEvents()
            }
        }
}
