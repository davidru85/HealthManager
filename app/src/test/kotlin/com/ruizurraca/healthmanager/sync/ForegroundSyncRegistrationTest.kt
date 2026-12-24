package com.ruizurraca.healthmanager.sync

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ProcessLifecycleOwner
import com.ruizurraca.healthmanager.core.data.sync.ForegroundSyncObserver
import com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator
import com.ruizurraca.healthmanager.core.data.sync.SyncLogger
import com.ruizurraca.healthmanager.core.data.sync.SyncRunFailure
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.PermissionState
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.SyncReport
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHealthAccessRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSettingsRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The process-level trigger: a foreground entry refreshes the permission snapshot and then asks the
 * coordinator for a run with the FOREGROUND trigger. A screen must never start a sync (AGENTS.md),
 * and a failure must stay inside the logger instead of crashing every later foreground entry.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ForegroundSyncRegistrationTest {
    private val now = Instant.parse("2026-12-22T10:00:00Z")

    private fun report() = SyncReport(SyncTrigger.FOREGROUND, now, now, emptyMap())

    private fun registration(
        scope: CoroutineScope,
        coordinator: SyncCoordinator,
        access: FakeHealthAccessRepository = FakeHealthAccessRepository(),
        logged: MutableList<String> = mutableListOf(),
        onboarded: Boolean = true,
        settings: FakeSettingsRepository = onboardedSettings(onboarded),
        syncStates: FakeSyncRepository = FakeSyncRepository(),
    ) = ForegroundSyncRegistration(
        observer = ForegroundSyncObserver(coordinator),
        healthAccess = access,
        scope = scope,
        logger = SyncLogger { logged += it },
        settings = settings,
        syncRepository = syncStates,
    )

    /**
     * `ProcessLifecycleOwner` outlives a test method and an observer added while it is already
     * STARTED is brought up to STARTED on the spot, which is a second `onStart`. Every test starts
     * from CREATED so `startProcess` is the only source of one.
     */
    @Before
    fun resetProcessLifecycle() {
        (ProcessLifecycleOwner.get().lifecycle as LifecycleRegistry).currentState = Lifecycle.State.CREATED
    }

    /** Moves the real process lifecycle to STARTED, which is what fires `onStart`. */
    private fun startProcess() {
        val registry = ProcessLifecycleOwner.get().lifecycle as LifecycleRegistry
        registry.currentState = Lifecycle.State.CREATED
        registry.currentState = Lifecycle.State.STARTED
    }

    @Test
    fun `given a foreground entry then the coordinator runs with the foreground trigger`() =
        runTest {
            val triggers = mutableListOf<SyncTrigger>()
            val coordinator =
                SyncCoordinator(
                    runner = { trigger, _ ->
                        triggers += trigger
                        report()
                    },
                    clock = Clock.fixed(now, ZoneOffset.UTC),
                    throttleWindow = Duration.ofMinutes(5),
                    lastRunAtEpochMs = { null },
                )
            registration(TestScope(StandardTestDispatcher(testScheduler)), coordinator).register()

            startProcess()
            advanceUntilIdle()

            assertEquals(listOf(SyncTrigger.FOREGROUND), triggers)
        }

    @Test
    fun `given a failing run then the failure is logged and no exception escapes`() =
        runTest {
            val logged = mutableListOf<String>()
            val coordinator =
                SyncCoordinator(
                    runner = { _, _ ->
                        throw SyncRunFailure(SyncFailure.PermissionMissing, IllegalStateException("revoked"))
                    },
                    clock = Clock.fixed(now, ZoneOffset.UTC),
                    throttleWindow = Duration.ofMinutes(5),
                    lastRunAtEpochMs = { null },
                )
            registration(TestScope(StandardTestDispatcher(testScheduler)), coordinator, logged = logged)
                .register()

            startProcess()
            advanceUntilIdle()

            // Guarded: an exception here would reach the thread handler and kill the process.
            assertTrue(logged.any { it.contains("foreground") })
        }

    @Test
    fun `given onboarding not completed then a foreground entry reads nothing`() =
        runTest {
            val triggers = mutableListOf<SyncTrigger>()
            val coordinator =
                SyncCoordinator(
                    runner = { trigger, _ ->
                        triggers += trigger
                        report()
                    },
                    clock = Clock.fixed(now, ZoneOffset.UTC),
                    throttleWindow = Duration.ofMinutes(5),
                    lastRunAtEpochMs = { null },
                )
            registration(TestScope(StandardTestDispatcher(testScheduler)), coordinator, onboarded = false)
                .register()

            startProcess()
            advanceUntilIdle()

            assertEquals(emptyList(), triggers)
        }

    @Test
    fun `given a granted type cached as permission missing then the foreground run is not throttled`() =
        runTest {
            val triggers = recordTriggers()
            val states =
                FakeSyncRepository().apply {
                    typeStates.value = mapOf(HealthDataType.STEPS to permissionMissing())
                }
            val coordinator = coordinator(triggers)

            registration(
                TestScope(StandardTestDispatcher(testScheduler)),
                coordinator,
                access = FakeHealthAccessRepository().apply { setPermissionState(grantedSteps()) },
                syncStates = states,
            ).register()

            startProcess()
            advanceUntilIdle()

            assertEquals(listOf(SyncTrigger.PERMISSIONS_GRANTED), triggers)
        }

    @Test
    fun `given onboarding completes after registering then one permission granted run starts`() =
        runTest {
            val triggers = recordTriggers()
            val settings = onboardedSettings(onboarded = false)
            registration(
                TestScope(StandardTestDispatcher(testScheduler)),
                coordinator(triggers),
                settings = settings,
            ).register()
            // The collector has to have seen the initial `false`; otherwise `drop(1)` swallows the
            // completion it is waiting for.
            advanceUntilIdle()

            settings.setOnboardingCompleted(true)
            advanceUntilIdle()

            assertEquals(listOf(SyncTrigger.PERMISSIONS_GRANTED), triggers)
        }

    private fun recordTriggers(): MutableList<SyncTrigger> = mutableListOf<SyncTrigger>()

    private fun coordinator(triggers: MutableList<SyncTrigger>) =
        SyncCoordinator(
            runner = { trigger, _ ->
                triggers += trigger
                report()
            },
            clock = Clock.fixed(now, ZoneOffset.UTC),
            throttleWindow = Duration.ofMinutes(5),
            lastRunAtEpochMs = { null },
        )

    private fun onboardedSettings(onboarded: Boolean) =
        FakeSettingsRepository().apply {
            state.value = state.value.copy(onboardingCompleted = onboarded)
        }

    private fun permissionMissing() =
        TypeSyncState(
            type = HealthDataType.STEPS,
            phase = TypePhase.PERMISSION_MISSING,
            lastSuccessAt = null,
            lastError = SyncFailure.PermissionMissing,
            importProgress = null,
        )

    private fun grantedSteps() =
        PermissionState(
            grantedTypes = setOf(HealthDataType.STEPS),
            backgroundGranted = false,
            historyGranted = false,
            backgroundFeatureAvailable = true,
            historyFeatureAvailable = true,
        )
}
