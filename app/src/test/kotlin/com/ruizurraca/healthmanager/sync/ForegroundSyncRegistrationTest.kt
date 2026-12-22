package com.ruizurraca.healthmanager.sync

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ProcessLifecycleOwner
import com.ruizurraca.healthmanager.core.data.sync.ForegroundSyncObserver
import com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator
import com.ruizurraca.healthmanager.core.data.sync.SyncLogger
import com.ruizurraca.healthmanager.core.data.sync.SyncRunFailure
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.SyncReport
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHealthAccessRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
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
class ForegroundSyncRegistrationTest {
    private val now = Instant.parse("2026-12-22T10:00:00Z")

    private fun report() = SyncReport(SyncTrigger.FOREGROUND, now, now, emptyMap())

    private fun registration(
        scope: CoroutineScope,
        coordinator: SyncCoordinator,
        access: FakeHealthAccessRepository = FakeHealthAccessRepository(),
        logged: MutableList<String> = mutableListOf(),
    ) = ForegroundSyncRegistration(
        observer = ForegroundSyncObserver(coordinator),
        healthAccess = access,
        scope = scope,
        logger = SyncLogger { logged += it },
    )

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
}
