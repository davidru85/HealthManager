package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.model.DATA_TYPE_ORDER
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The overview is the settings screen's only source of sync truth, so its two traps are pinned:
 * `isRunning` comes from `pending`, never from the phase, and a missing row is NEVER_SYNCED rather
 * than a success.
 */
class ObserveSyncOverviewUseCaseTest {
    private val repository = FakeSyncRepository()
    private val useCase = ObserveSyncOverviewUseCase(repository)

    private fun state(
        type: HealthDataType,
        phase: TypePhase = TypePhase.UP_TO_DATE,
        lastSuccessAt: java.time.Instant? = TestDates.NOW,
        lastError: SyncFailure? = null,
    ) = TypeSyncState(
        type = type,
        phase = phase,
        lastSuccessAt = lastSuccessAt,
        lastError = lastError,
        // The model requires progress exactly while IMPORTING, so the fixture must honour it.
        importProgress =
            if (phase == TypePhase.IMPORTING) {
                com.ruizurraca.healthmanager.core.model
                    .ImportProgress(completedBlocks = 1, totalBlocks = 5)
            } else {
                null
            },
    )

    @Test
    fun `given no stored state then all six types are listed in order`() =
        runTest {
            useCase().test {
                val rows = awaitItem()

                assertEquals(DATA_TYPE_ORDER, rows.map { it.type })
                assertTrue(rows.all { it.phase == TypePhase.NEVER_SYNCED })
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a stored state then it is used as is`() =
        runTest {
            repository.typeStates.value = mapOf(HealthDataType.STEPS to state(HealthDataType.STEPS))

            useCase().test {
                val row = awaitItem().single { it.type == HealthDataType.STEPS }
                assertEquals(TypePhase.UP_TO_DATE, row.phase)
                assertEquals(TestDates.NOW, row.lastSuccessAt)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given every phase then each is reported unchanged`() =
        runTest {
            TypePhase.entries.forEach { phase ->
                repository.typeStates.value =
                    mapOf(HealthDataType.STEPS to state(HealthDataType.STEPS, phase = phase))

                useCase().test {
                    assertEquals(phase, awaitItem().single { it.type == HealthDataType.STEPS }.phase)
                    cancelAndIgnoreRemainingEvents()
                }
            }
        }

    @Test
    fun `given a pending type and a finished one then only the pending one is running`() =
        runTest {
            repository.typeStates.value =
                mapOf(
                    HealthDataType.STEPS to state(HealthDataType.STEPS),
                    HealthDataType.SLEEP to state(HealthDataType.SLEEP),
                )
            repository.status.value = SyncStatus.Running(TestDates.NOW, pending = setOf(HealthDataType.SLEEP))

            useCase().test {
                val rows = awaitItem()
                assertTrue(rows.single { it.type == HealthDataType.SLEEP }.isRunning)
                // A finished type must not look busy just because another is still working.
                assertFalse(rows.single { it.type == HealthDataType.STEPS }.isRunning)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given importing but not pending then it is not running`() =
        runTest {
            repository.typeStates.value =
                mapOf(
                    HealthDataType.STEPS to
                        TypeSyncState(
                            type = HealthDataType.STEPS,
                            phase = TypePhase.IMPORTING,
                            lastSuccessAt = null,
                            lastError = null,
                            importProgress =
                                com.ruizurraca.healthmanager.core.model.ImportProgress(
                                    completedBlocks = 2,
                                    totalBlocks = 5,
                                ),
                        ),
                )

            useCase().test {
                // IMPORTING is a stored phase, not a live signal: inferring running from it lies.
                assertFalse(awaitItem().single { it.type == HealthDataType.STEPS }.isRunning)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given idle then nothing is running`() =
        runTest {
            repository.status.value = SyncStatus.Idle(TestDates.NOW)

            useCase().test {
                assertTrue(awaitItem().none { it.isRunning })
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a failure then it is reported with its phase`() =
        runTest {
            repository.typeStates.value =
                mapOf(
                    HealthDataType.STEPS to
                        state(
                            HealthDataType.STEPS,
                            phase = TypePhase.FAILED,
                            lastError = SyncFailure.QuotaExceeded,
                        ),
                )

            useCase().test {
                val row = awaitItem().single { it.type == HealthDataType.STEPS }
                assertEquals(TypePhase.FAILED, row.phase)
                assertEquals(SyncFailure.QuotaExceeded, row.lastFailure)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given an unresolved type then its success is null`() =
        runTest {
            repository.typeStates.value =
                mapOf(HealthDataType.STEPS to state(HealthDataType.STEPS, lastSuccessAt = null))

            useCase().test {
                assertNull(awaitItem().single { it.type == HealthDataType.STEPS }.lastSuccessAt)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given identical emissions then no duplicate list`() =
        runTest {
            repository.status.value = SyncStatus.Idle(TestDates.NOW)

            useCase().test {
                awaitItem()
                repository.typeStates.value =
                    mapOf(HealthDataType.STEPS to state(HealthDataType.STEPS))
                awaitItem()
                // Setting the same value must not emit again: the screen would blink.
                repository.typeStates.value =
                    mapOf(HealthDataType.STEPS to state(HealthDataType.STEPS))
                expectNoEvents()
                cancelAndIgnoreRemainingEvents()
            }
        }
}
