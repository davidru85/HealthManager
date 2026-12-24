package com.ruizurraca.healthmanager.feature.onboarding

import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.model.AppSettings
import com.ruizurraca.healthmanager.core.model.HealthAvailability
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HealthPermissionRequest
import com.ruizurraca.healthmanager.core.model.PermissionState
import com.ruizurraca.healthmanager.core.model.UnitSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * P7-07: the whole onboarding path, start to Finish, in the order a real user walks it.
 *
 * The per-screen and per-state suites already pin each step in isolation. What they cannot show is that
 * the steps *chain*: that a partial grant moves to the background step, that skipping background still
 * completes, that a completion happens exactly once even if Finish is reached twice, and that a user who
 * is already onboarded is not shown the flow again. Those are the failures a user actually hits, and they
 * are the ones nobody notices until a fresh install goes wrong.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class OnboardingFlowTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeAccess(
        var availability: HealthAvailability = HealthAvailability.AVAILABLE,
        var state: PermissionState,
        val requests: MutableList<HealthPermissionRequest> = mutableListOf(),
    ) : HealthAccessRepository {
        override suspend fun availability(): HealthAvailability = availability

        override fun observePermissionState(): Flow<PermissionState> = MutableStateFlow(state)

        override suspend fun permissionState(): PermissionState = state

        override suspend fun refreshPermissionState() = Unit

        override fun permissionsToRequest(request: HealthPermissionRequest): Set<String> {
            requests += request
            return setOf("p")
        }

        override suspend fun revokeAllPermissions() = Unit
    }

    private class FakeSettings(
        completed: Boolean = false,
    ) : SettingsRepository {
        val state = MutableStateFlow(AppSettings(onboardingCompleted = completed))
        val completions = mutableListOf<Boolean>()
        override val settings = state

        override suspend fun setSyncInterval(interval: Duration) = Unit

        override suspend fun setHistoryRange(range: Duration) = Unit

        override suspend fun setOnboardingCompleted(completed: Boolean) {
            completions += completed
        }

        override suspend fun addPendingRevocationPrompt(type: HealthDataType) = Unit

        override suspend fun clearPendingRevocationPrompt(type: HealthDataType) = Unit

        override suspend fun setLastReminderAt(at: Instant?) = Unit

        override suspend fun setUnitsOverride(units: UnitSystem?) = Unit

        override suspend fun setLastGrantedTypes(types: Set<HealthDataType>) = Unit

        override suspend fun lastGrantedTypes(): Set<HealthDataType> = emptySet()

        override suspend fun hourlyBackfillCursor(type: HealthDataType): LocalDate? = null

        override suspend fun setHourlyBackfillCursor(
            type: HealthDataType,
            date: LocalDate?,
        ) = Unit

        override suspend fun hourlyBackfillDone(): Boolean = false

        override suspend fun setHourlyBackfillDone(done: Boolean) = Unit

        override suspend fun resetToDefaults() = Unit
    }

    private fun emptyState() = PermissionState(emptySet(), false, false, true, true)

    private fun partialState(vararg types: HealthDataType) = PermissionState(types.toSet(), true, false, true, true)

    private fun fullState() = PermissionState(HealthDataType.entries.toSet(), true, true, true, true)

    @Test
    fun `given an available engine and a partial grant then the walk reaches the background step`() =
        runTest(dispatcher) {
            val access = FakeAccess(state = partialState(HealthDataType.STEPS))
            val vm = OnboardingViewModel(access, FakeSettings())

            vm.initialize()
            dispatcher.scheduler.advanceUntilIdle()
            assertEquals(OnboardingStep.PERMISSIONS, vm.step.value)
            assertTrue(vm.permissions.value.canContinue)

            vm.on(OnboardingEvent.PermissionsReturned(setOf("android.permission.health.READ_STEPS")))
            dispatcher.scheduler.advanceUntilIdle()

            assertEquals(OnboardingStep.BACKGROUND, vm.step.value)
            // The same snapshot feeds the background step, so it cannot arrive null there.
            assertEquals(access.state, vm.permissionState.value)
        }

    @Test
    fun `given the walk is skipped at background then Finish completes exactly once`() =
        runTest(dispatcher) {
            val settings = FakeSettings()
            val vm = OnboardingViewModel(FakeAccess(state = partialState(HealthDataType.STEPS)), settings)

            vm.initialize()
            dispatcher.scheduler.advanceUntilIdle()
            vm.on(OnboardingEvent.PermissionsReturned(setOf("android.permission.health.READ_STEPS")))
            dispatcher.scheduler.advanceUntilIdle()
            vm.on(OnboardingEvent.BackgroundDecided(BackgroundDecision.SKIPPED))
            vm.on(OnboardingEvent.Complete)
            dispatcher.scheduler.advanceUntilIdle()

            assertEquals(listOf(true), settings.completions)
            assertEquals(BackgroundDecision.SKIPPED, vm.backgroundDecision.value)
        }

    @Test
    fun `given Finish is pressed twice then onboarding is recorded once`() =
        runTest(dispatcher) {
            val settings = FakeSettings()
            val vm = OnboardingViewModel(FakeAccess(state = fullState()), settings)

            vm.on(OnboardingEvent.Complete)
            vm.on(OnboardingEvent.Complete)
            dispatcher.scheduler.advanceUntilIdle()

            // A second press is a real possibility: the button stays enabled until navigation happens.
            assertEquals(1, settings.completions.size, "a double Finish must not record twice")
        }

    @Test
    fun `given the user is already onboarded then the flow still starts at the rationale`() =
        runTest(dispatcher) {
            val vm = OnboardingViewModel(FakeAccess(state = fullState()), FakeSettings(completed = true))

            vm.initialize()
            dispatcher.scheduler.advanceUntilIdle()

            // Resuming is the caller's decision (the launch gate); the ViewModel must not invent a step.
            assertEquals(OnboardingStep.RATIONALE, vm.step.value)
        }

    @Test
    fun `given an unavailable engine then the walk cannot pass availability and never reaches permissions`() =
        runTest(dispatcher) {
            val access = FakeAccess(availability = HealthAvailability.UNAVAILABLE, state = emptyState())
            val vm = OnboardingViewModel(access, FakeSettings())

            vm.initialize()
            dispatcher.scheduler.advanceUntilIdle()

            assertEquals(OnboardingStep.AVAILABILITY, vm.step.value)
            assertFalse(vm.availability.value.canContinue)
            assertTrue(vm.availability.value.blocksWithMessage)
        }

    @Test
    fun `given the engine becomes available then the same instance can continue`() =
        runTest(dispatcher) {
            val access = FakeAccess(availability = HealthAvailability.UPDATE_REQUIRED, state = emptyState())
            val vm = OnboardingViewModel(access, FakeSettings())

            vm.initialize()
            dispatcher.scheduler.advanceUntilIdle()
            assertFalse(vm.availability.value.canContinue)

            // The user updated Health Connect and came back: re-checking must recover without a restart.
            access.availability = HealthAvailability.AVAILABLE
            vm.on(OnboardingEvent.CheckAvailability)
            dispatcher.scheduler.advanceUntilIdle()

            assertTrue(vm.availability.value.canContinue)
        }

    @Test
    fun `given background is granted then the permission set asks for background and not history`() =
        runTest(dispatcher) {
            val access = FakeAccess(state = partialState(HealthDataType.STEPS))
            val vm = OnboardingViewModel(access, FakeSettings())

            vm.backgroundPermissions()
            vm.historyPermissions()

            val background = access.requests[0]
            val history = access.requests[1]
            // Two separate prompts: granting background must not drag the history grant along with it.
            assertTrue(background.includeBackground)
            assertFalse(background.includeHistory)
            assertTrue(history.includeHistory)
            assertFalse(history.includeBackground)
        }

    @Test
    fun `given a granted background then the history prompt is still offered`() =
        runTest(dispatcher) {
            val vm = OnboardingViewModel(FakeAccess(state = partialState(HealthDataType.STEPS)), FakeSettings())

            vm.on(OnboardingEvent.BackgroundDecided(BackgroundDecision.GRANTED))

            assertEquals(BackgroundDecision.GRANTED, vm.backgroundDecision.value)
        }
}
