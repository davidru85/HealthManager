package com.ruizurraca.healthmanager.core.testing.fakes

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.domain.repository.WipeResult
import com.ruizurraca.healthmanager.core.model.AppSettings
import com.ruizurraca.healthmanager.core.model.DailyCalories
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HealthPermissionRequest
import com.ruizurraca.healthmanager.core.model.ImportProgress
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import com.ruizurraca.healthmanager.core.model.UnitSystem
import com.ruizurraca.healthmanager.core.testing.TestDates
import kotlinx.coroutines.test.runTest
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FakesTest {
    private val days = TestDates.day(13)..TestDates.day(15)

    @Test
    fun `given a fake steps repository when setting data then collectors receive it`() =
        runTest {
            val repository = FakeStepsRepository()
            val steps = DailySteps(TestDates.day(13), total = 1200, computedAt = TestDates.NOW)

            repository.observeDaily(days).test {
                assertEquals(emptyList(), awaitItem())
                repository.data.value = listOf(steps)
                assertEquals(listOf(steps), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a fake calories repository when setting data then collectors receive it`() =
        runTest {
            val repository = FakeCaloriesRepository()
            val calories =
                DailyCalories(TestDates.day(13), totalKcal = 2000.0, activeKcal = null, computedAt = TestDates.NOW)

            repository.observeDaily(days).test {
                awaitItem()
                repository.data.value = listOf(calories)
                assertEquals(listOf(calories), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a fake exercise repository when setting data then collectors receive it`() =
        runTest {
            val repository = FakeExerciseRepository()

            repository.observeSessions(days).test {
                assertEquals(emptyList(), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a fake sleep repository when setting data then collectors receive it`() =
        runTest {
            val repository = FakeSleepRepository()

            repository.observeDays(days).test {
                assertEquals(emptyList(), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a fake weight repository when setting data then both flows are observed`() =
        runTest {
            val repository = FakeWeightRepository()

            repository.observeEntries(days).test {
                assertEquals(emptyList(), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
            repository.observeLatest().test {
                assertEquals(null, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a fake heart rate repository when setting data then collectors receive it`() =
        runTest {
            val repository = FakeHeartRateRepository()

            repository.observeDaily(days).test {
                assertEquals(emptyList(), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a fake sync repository when syncing then the trigger is recorded`() =
        runTest {
            val repository = FakeSyncRepository()

            repository.sync(SyncTrigger.MANUAL)

            assertEquals(listOf(SyncTrigger.MANUAL), repository.syncCalls)
        }

    @Test
    fun `given a fake sync repository when publishing a type state then observers receive it`() =
        runTest {
            val repository = FakeSyncRepository()
            val state = TypeSyncState(HealthDataType.STEPS, TypePhase.IMPORTING, null, null, ImportProgress(1, 5))

            repository.observeTypeStates().test {
                assertEquals(emptyMap(), awaitItem())
                repository.typeStates.value = mapOf(HealthDataType.STEPS to state)
                assertEquals(mapOf(HealthDataType.STEPS to state), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a fake source priority repository when reordering then the call is recorded`() =
        runTest {
            val repository = FakeSourcePriorityRepository()

            repository.reorder(HealthDataType.STEPS, listOf("a", "b"))

            assertEquals(listOf(HealthDataType.STEPS to listOf("a", "b")), repository.reorders)
        }

    @Test
    fun `given a fake settings repository when updating then the state changes and reset restores defaults`() =
        runTest {
            val repository = FakeSettingsRepository()

            repository.setSyncInterval(Duration.ofHours(2))
            repository.setOnboardingCompleted(true)
            repository.addPendingRevocationPrompt(HealthDataType.SLEEP)
            repository.setUnitsOverride(UnitSystem.IMPERIAL)

            assertEquals(Duration.ofHours(2), repository.state.value.syncInterval)
            assertTrue(repository.state.value.onboardingCompleted)
            assertEquals(setOf(HealthDataType.SLEEP), repository.state.value.pendingRevocationPrompts)

            repository.resetToDefaults()

            assertEquals(1, repository.resetCalls)
            assertEquals(AppSettings(), repository.state.value)
        }

    @Test
    fun `given a fake health access repository when requesting permissions then the type names are returned`() =
        runTest {
            val repository = FakeHealthAccessRepository()

            val requested =
                repository.permissionsToRequest(
                    HealthPermissionRequest(types = setOf(HealthDataType.STEPS, HealthDataType.SLEEP)),
                )

            assertEquals(setOf("STEPS", "SLEEP"), requested)
            repository.revokeAllPermissions()
            assertEquals(1, repository.revokeCalls.size)
        }

    @Test
    fun `given a fake data lifecycle repository when wiping fails then the result is returned`() =
        runTest {
            val repository = FakeDataLifecycleRepository()
            repository.wipeResult = WipeResult.FAILURE

            assertEquals(WipeResult.FAILURE, repository.wipeAllLocalData())
            assertEquals(1, repository.wipeCalls.size)
        }
}
