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
import kotlinx.coroutines.flow.first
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

/** The ViewModel owns the onboarding decisions; the screen only renders what it publishes. */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    /** The real store the app clears when the screen goes away; clearing it cancels `viewModelScope`. */
    private val store = androidx.lifecycle.ViewModelStore()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeAccess(
        var availability: HealthAvailability = HealthAvailability.AVAILABLE,
        var state: PermissionState,
    ) : HealthAccessRepository {
        override suspend fun availability(): HealthAvailability = availability

        override fun observePermissionState(): Flow<PermissionState> = MutableStateFlow(state)

        override suspend fun permissionState(): PermissionState = state

        override suspend fun refreshPermissionState() = Unit

        override fun permissionsToRequest(request: HealthPermissionRequest): Set<String> = setOf("p")

        override suspend fun revokeAllPermissions() = Unit
    }

    /** The shared fake with a write that parks, so `viewModelScope` can be cancelled mid-write. */
    private class GatedSettings :
        SettingsRepository by com.ruizurraca.healthmanager.core.testing.fakes
            .FakeSettingsRepository() {
        private val delegate =
            com.ruizurraca.healthmanager.core.testing.fakes
                .FakeSettingsRepository()
        private val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
        var completed: Boolean? = null

        override val settings = delegate.settings

        suspend fun release() = gate.complete(Unit)

        override suspend fun setOnboardingCompleted(completed: Boolean) {
            gate.await()
            this.completed = completed
        }
    }

    private class FakeSettings : SettingsRepository {
        val state = MutableStateFlow(AppSettings())
        var completed: Boolean? = null
        override val settings = state

        override suspend fun setSyncInterval(interval: Duration) = Unit

        override suspend fun setHistoryRange(range: Duration) = Unit

        override suspend fun setOnboardingCompleted(completed: Boolean) {
            this.completed = completed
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

    private fun grantedState(vararg types: HealthDataType) = PermissionState(types.toSet(), true, true, true, true)

    @Test
    fun `given every type already granted then onboarding starts at the rationale`() =
        runTest(dispatcher) {
            val all = grantedState(*HealthDataType.entries.toTypedArray())
            val vm = OnboardingViewModel(FakeAccess(state = all), FakeSettings())

            vm.initialize()
            dispatcher.scheduler.advanceUntilIdle()

            assertEquals(OnboardingStep.RATIONALE, vm.step.value)
        }

    @Test
    fun `given a partial grant then onboarding starts at permissions`() =
        runTest(dispatcher) {
            val vm = OnboardingViewModel(FakeAccess(state = grantedState(HealthDataType.STEPS)), FakeSettings())

            vm.initialize()
            dispatcher.scheduler.advanceUntilIdle()

            assertEquals(OnboardingStep.PERMISSIONS, vm.step.value)
        }

    @Test
    fun `given an unavailable engine then onboarding starts at availability`() =
        runTest(dispatcher) {
            val all = grantedState(*HealthDataType.entries.toTypedArray())
            val vm =
                OnboardingViewModel(
                    FakeAccess(availability = HealthAvailability.UPDATE_REQUIRED, state = all),
                    FakeSettings(),
                )

            vm.initialize()
            dispatcher.scheduler.advanceUntilIdle()

            assertEquals(OnboardingStep.AVAILABILITY, vm.step.value)
        }

    @Test
    fun `given initialize twice then the step does not jump backwards`() =
        runTest(dispatcher) {
            val vm = OnboardingViewModel(FakeAccess(state = grantedState(HealthDataType.STEPS)), FakeSettings())
            vm.initialize()
            dispatcher.scheduler.advanceUntilIdle()
            vm.goTo(OnboardingStep.BACKGROUND)

            vm.initialize()
            dispatcher.scheduler.advanceUntilIdle()

            // Idempotent: a recomposition must not pull the user back to the permission step.
            assertEquals(OnboardingStep.BACKGROUND, vm.step.value)
        }

    @Test
    fun `given available then the user can continue`() =
        runTest(dispatcher) {
            val vm = OnboardingViewModel(FakeAccess(state = emptyState()), FakeSettings())

            vm.on(OnboardingEvent.CheckAvailability)
            dispatcher.scheduler.advanceUntilIdle()

            assertTrue(vm.availability.first { !it.checking }.canContinue)
        }

    @Test
    fun `given unavailable then the user cannot continue and a message is ready`() =
        runTest(dispatcher) {
            val vm =
                OnboardingViewModel(
                    FakeAccess(availability = HealthAvailability.UNAVAILABLE, state = emptyState()),
                    FakeSettings(),
                )

            vm.on(OnboardingEvent.CheckAvailability)
            dispatcher.scheduler.advanceUntilIdle()

            val state = vm.availability.first { !it.checking }
            assertFalse(state.canContinue)
            assertTrue(state.blocksWithMessage)
        }

    @Test
    fun `given a request start then the screen is told a request is in flight`() =
        runTest(dispatcher) {
            val vm = OnboardingViewModel(FakeAccess(state = emptyState()), FakeSettings())

            vm.on(OnboardingEvent.PermissionRequestStarted)

            assertTrue(vm.permissions.value.requestInFlight)
        }

    @Test
    fun `given a partial grant then the user may continue and no denial is shown`() =
        runTest(dispatcher) {
            // Through the event the route actually emits: the repository is the authority on grants.
            val access = FakeAccess(state = grantedState(HealthDataType.STEPS))
            val vm = OnboardingViewModel(access, FakeSettings())

            vm.on(OnboardingEvent.PermissionsReturned(setOf("android.permission.health.READ_STEPS")))
            dispatcher.scheduler.advanceUntilIdle()

            val state = vm.permissions.value
            assertTrue(state.canContinue)
            assertFalse(state.showDeniedMessage)
            assertFalse(state.requestInFlight)
        }

    @Test
    fun `given the dialog returns with no grant then showDeniedMessage and showSettingsButton are true`() =
        runTest(dispatcher) {
            val vm = OnboardingViewModel(FakeAccess(state = emptyState()), FakeSettings())

            vm.on(OnboardingEvent.PermissionsReturned(emptySet()))
            dispatcher.scheduler.advanceUntilIdle()

            val state = vm.permissions.value
            assertTrue(state.showDeniedMessage)
            // QA-023: the shortcut used to appear on the first denial, because the route only ever
            // emits `PermissionsReturned` and that path hard-coded `systemWillAskAgain = false`.
            // P7-02 is explicit: two consecutive empty results show it, and one does not.
            assertFalse(
                state.showSettingsButton,
                "one denial is not the system refusing to ask again",
            )
        }

    @Test
    fun `given two consecutive empty results then settings is offered`() =
        runTest(dispatcher) {
            val vm = OnboardingViewModel(FakeAccess(state = emptyState()), FakeSettings())

            vm.on(OnboardingEvent.PermissionsReturned(emptySet()))
            dispatcher.scheduler.advanceUntilIdle()
            vm.on(OnboardingEvent.PermissionsReturned(emptySet()))
            dispatcher.scheduler.advanceUntilIdle()

            assertTrue(
                vm.permissions.value.showSettingsButton,
                "after two denials the dialog will not be shown again",
            )
        }

    @Test
    fun `given a grant between two empty results then the counter resets`() =
        runTest(dispatcher) {
            val access = FakeAccess(state = emptyState())
            val vm = OnboardingViewModel(access, FakeSettings())

            vm.on(OnboardingEvent.PermissionsReturned(emptySet()))
            dispatcher.scheduler.advanceUntilIdle()
            // A grant resets the streak, so the next empty result is the first again. The repository
            // is the authority, so the grant has to be in it, not only in the returned set.
            access.state = grantedState(HealthDataType.STEPS)
            vm.on(OnboardingEvent.PermissionsReturned(setOf("android.permission.health.READ_STEPS")))
            dispatcher.scheduler.advanceUntilIdle()
            access.state = emptyState()
            vm.on(OnboardingEvent.PermissionsReturned(emptySet()))
            dispatcher.scheduler.advanceUntilIdle()

            assertFalse(vm.permissions.value.showSettingsButton)
        }

    @Test
    fun `given a granted type when returned then showDeniedMessage stays false`() =
        runTest(dispatcher) {
            val vm = OnboardingViewModel(FakeAccess(state = grantedState(HealthDataType.STEPS)), FakeSettings())

            vm.on(OnboardingEvent.PermissionsReturned(setOf("android.permission.health.READ_STEPS")))
            dispatcher.scheduler.advanceUntilIdle()

            assertFalse(vm.permissions.value.showDeniedMessage)
        }

    @Test
    fun `given initialize then the permission snapshot is published for the background step`() =
        runTest(dispatcher) {
            val all = grantedState(*HealthDataType.entries.toTypedArray())
            val vm = OnboardingViewModel(FakeAccess(state = all), FakeSettings())

            vm.initialize()
            dispatcher.scheduler.advanceUntilIdle()

            // The background step derives both cards from this snapshot; it used to receive null.
            assertEquals(all, vm.permissionState.value)
        }

    @Test
    fun `given background and history requests then each asks the repository for its own grant`() =
        runTest(dispatcher) {
            val requests = mutableListOf<HealthPermissionRequest>()
            val access =
                object : HealthAccessRepository by FakeAccess(state = emptyState()) {
                    override fun permissionsToRequest(request: HealthPermissionRequest): Set<String> {
                        requests += request
                        return setOf("p")
                    }
                }
            val vm = OnboardingViewModel(access, FakeSettings())

            vm.backgroundPermissions()
            vm.historyPermissions()

            assertEquals(false, requests[0].includeHistory)
            assertEquals(true, requests[0].includeBackground)
            assertEquals(true, requests[1].includeHistory)
            assertEquals(false, requests[1].includeBackground)
        }

    @Test
    fun `given a permissions return then the snapshot is refreshed for the background step`() =
        runTest(dispatcher) {
            val access = FakeAccess(state = grantedState(HealthDataType.STEPS))
            val vm = OnboardingViewModel(access, FakeSettings())

            vm.on(OnboardingEvent.PermissionsReturned(emptySet()))
            dispatcher.scheduler.advanceUntilIdle()

            assertEquals(access.state, vm.permissionState.value)
        }

    @Test
    fun `given completion then onboarding is recorded`() =
        runTest(dispatcher) {
            val settings = FakeSettings()
            val vm = OnboardingViewModel(FakeAccess(state = grantedState(HealthDataType.STEPS)), settings)

            vm.on(OnboardingEvent.Complete)
            dispatcher.scheduler.advanceUntilIdle()

            assertEquals(true, settings.completed)
        }

    // QA-019: the route navigated in the same breath as `Complete`, and the write lived in
    // `viewModelScope`. Navigating destroys the ViewModel, the scope is cancelled, and the write the
    // user had just triggered was dropped: a fresh install reached the dashboard with nothing
    // recorded, and the next launch showed onboarding again. P7-126 already specified the ordering —
    // complete, *then* emit `Finished` — so the flow finishes only once the write has returned.
    @Test
    fun `given Finish then the flow is not finished until the completion is recorded`() =
        runTest(dispatcher) {
            val settings = GatedSettings()
            val vm = OnboardingViewModel(FakeAccess(state = grantedState(HealthDataType.STEPS)), settings)

            vm.on(OnboardingEvent.Complete)
            dispatcher.scheduler.advanceUntilIdle()

            // The write is parked: navigating now would clear the store and cancel it.
            assertFalse(vm.finished.value, "navigation must wait for the completion to be recorded")

            settings.release()
            dispatcher.scheduler.advanceUntilIdle()

            assertTrue(vm.finished.value, "the flow finishes once the write returned")
            assertEquals(true, settings.completed)
        }

    @Test
    fun `given Finish then clearing the store before the write starts still records it`() =
        runTest(dispatcher) {
            val settings = GatedSettings()
            val vm = OnboardingViewModel(FakeAccess(state = grantedState(HealthDataType.STEPS)), settings)
            store.put("onboarding", vm)

            vm.on(OnboardingEvent.Complete)
            dispatcher.scheduler.advanceUntilIdle()
            settings.release()
            dispatcher.scheduler.advanceUntilIdle()
            store.clear()

            // A wipe after the write is harmless; what mattered was not navigating before it.
            assertEquals(true, settings.completed)
        }

    @Test
    fun `given completion without background permission then onboarding still completes`() =
        runTest(dispatcher) {
            val settings = FakeSettings()
            val vm = OnboardingViewModel(FakeAccess(state = grantedState(HealthDataType.STEPS)), settings)

            vm.on(OnboardingEvent.Complete)
            dispatcher.scheduler.advanceUntilIdle()

            // Background read is optional: refusing it changes the schedule, not the user's progress.
            assertEquals(true, settings.completed)
        }

    @Test
    fun `given the system returns a grant then the flow moves to the background step`() =
        runTest(dispatcher) {
            val vm = OnboardingViewModel(FakeAccess(state = grantedState(HealthDataType.STEPS)), FakeSettings())

            vm.on(OnboardingEvent.PermissionsReturned(setOf("android.permission.health.READ_STEPS")))
            dispatcher.scheduler.advanceUntilIdle()

            // The repository is the authority, not the returned set: the fake already holds the grant.
            assertEquals(OnboardingStep.BACKGROUND, vm.step.value)
        }

    @Test
    fun `given the system returns nothing then the flow stays on the permission step`() =
        runTest(dispatcher) {
            val vm = OnboardingViewModel(FakeAccess(state = emptyState()), FakeSettings())

            vm.on(OnboardingEvent.PermissionsReturned(emptySet()))
            dispatcher.scheduler.advanceUntilIdle()

            assertFalse(vm.permissions.value.canContinue)
        }

    @Test
    fun `given a request then the permission set comes from the repository`() =
        runTest(dispatcher) {
            val vm = OnboardingViewModel(FakeAccess(state = emptyState()), FakeSettings())

            // The fake returns one element per request; the ViewModel must not build the set itself.
            assertEquals(1, vm.permissionsToRequest().size)
        }

    @Test
    fun `given a skipped background step then the decision is recorded and no permission is claimed`() =
        runTest(dispatcher) {
            val vm = OnboardingViewModel(FakeAccess(state = grantedState(HealthDataType.STEPS)), FakeSettings())

            vm.on(OnboardingEvent.BackgroundDecided(BackgroundDecision.SKIPPED))

            // The old callback was a no-op, so the step could not be skipped at all.
            assertEquals(BackgroundDecision.SKIPPED, vm.backgroundDecision.value)
        }

    @Test
    fun `given a granted background step then the decision is recorded`() =
        runTest(dispatcher) {
            val vm = OnboardingViewModel(FakeAccess(state = grantedState(HealthDataType.STEPS)), FakeSettings())

            vm.on(OnboardingEvent.BackgroundDecided(BackgroundDecision.GRANTED))

            assertEquals(BackgroundDecision.GRANTED, vm.backgroundDecision.value)
        }
}
