package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncReport
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * P17-02: a sync the user asked for is always shown, also when it joins an automatic run. The flag
 * lives on the status (process-wide), upgrades the status in flight, and resets when no run is left.
 */
class SyncCoordinatorUserRequestedTest {
    private val start = Instant.parse("2026-12-15T10:00:00Z")
    private val clock = Clock.fixed(start, ZoneOffset.UTC)

    private class Engine : SyncRunner {
        var runs = 0
        val started = CompletableDeferred<Unit>()
        var gate: CompletableDeferred<Unit>? = null
        var failWith: Throwable? = null

        override suspend fun run(
            trigger: SyncTrigger,
            status: (Set<HealthDataType>) -> Unit,
        ): SyncReport {
            runs += 1
            status(setOf(HealthDataType.STEPS))
            started.complete(Unit)
            gate?.await()
            failWith?.let { throw it }
            return SyncReport(trigger, Instant.EPOCH, Instant.EPOCH, emptyMap())
        }
    }

    private fun coordinator(engine: SyncRunner) =
        SyncCoordinator(
            runner = engine,
            clock = clock,
            throttleWindow = Duration.ofMinutes(5),
            lastRunAtEpochMs = { null },
        )

    private fun SyncStatus.running(): SyncStatus.Running = assertIs(this)

    private fun List<SyncStatus>.running() = filterIsInstance<SyncStatus.Running>()

    @Test
    fun `given a manual run then running is published as user requested`() =
        runTest {
            val seen = mutableListOf<SyncStatus>()

            coordinator(Engine()).sync(SyncTrigger.MANUAL, userRequested = true) { seen += it }

            assertTrue(seen.running().isNotEmpty())
            assertTrue(seen.running().all { it.userRequested })
        }

    @Test
    fun `given a foreground run then running is not user requested`() =
        runTest {
            val seen = mutableListOf<SyncStatus>()

            coordinator(Engine()).sync(SyncTrigger.FOREGROUND) { seen += it }

            assertTrue(seen.running().isNotEmpty())
            assertTrue(seen.running().none { it.userRequested })
        }

    @Test
    fun `given a periodic run then running is not user requested`() =
        runTest {
            val seen = mutableListOf<SyncStatus>()

            coordinator(Engine()).sync(SyncTrigger.PERIODIC) { seen += it }

            assertTrue(seen.running().none { it.userRequested })
        }

    @Test
    fun `given the call shape history uses then its manual run stays quiet`() =
        runTest {
            val seen = mutableListOf<SyncStatus>()

            // HistoryRepositoryImpl calls `coordinator.sync(MANUAL)` directly, without the flag: the
            // trigger alone must not make it visible, because "Load more" has its own footer spinner.
            coordinator(Engine()).sync(SyncTrigger.MANUAL) { seen += it }

            assertTrue(seen.running().isNotEmpty())
            assertTrue(seen.running().none { it.userRequested })
        }

    @Test
    fun `given a permission grant then running is not user requested`() =
        runTest {
            val seen = mutableListOf<SyncStatus>()

            coordinator(Engine()).sync(SyncTrigger.PERMISSIONS_GRANTED) { seen += it }

            // A grant starts the first import on its own; it is not a control the user pressed.
            assertTrue(seen.running().none { it.userRequested })
        }

    @Test
    fun `given a manual request joining a foreground run then the status is republished as requested`() =
        runTest {
            val engine = Engine().apply { gate = CompletableDeferred() }
            val coordinator = coordinator(engine)

            val owner = async { coordinator.sync(SyncTrigger.FOREGROUND) }
            engine.started.await()
            assertFalse(
                coordinator.status.value
                    .running()
                    .userRequested,
            )

            val joiner = async { coordinator.sync(SyncTrigger.MANUAL, userRequested = true) }
            advanceUntilIdle()

            // The status the whole process reads carries the upgrade, not only the joiner's callback.
            val upgraded = coordinator.status.value.running()
            assertTrue(upgraded.userRequested)
            assertEquals(setOf(HealthDataType.STEPS), upgraded.pending)

            engine.gate!!.complete(Unit)
            owner.await()
            joiner.await()
            assertEquals(1, engine.runs)
        }

    @Test
    fun `given a foreground request joining a manual run then the flag stays set`() =
        runTest {
            val engine = Engine().apply { gate = CompletableDeferred() }
            val coordinator = coordinator(engine)

            val owner = async { coordinator.sync(SyncTrigger.MANUAL, userRequested = true) }
            engine.started.await()
            val joiner = async { coordinator.sync(SyncTrigger.FOREGROUND) }
            advanceUntilIdle()

            assertTrue(
                coordinator.status.value
                    .running()
                    .userRequested,
            )

            engine.gate!!.complete(Unit)
            owner.await()
            joiner.await()
        }

    @Test
    fun `given an automatic request joining a manual run then the flag is not cleared`() =
        runTest {
            val engine = Engine().apply { gate = CompletableDeferred() }
            val coordinator = coordinator(engine)

            val owner = async { coordinator.sync(SyncTrigger.MANUAL, userRequested = true) }
            engine.started.await()
            val joiner = async { coordinator.sync(SyncTrigger.PERIODIC) }
            advanceUntilIdle()

            assertTrue(
                coordinator.status.value
                    .running()
                    .userRequested,
            )

            engine.gate!!.complete(Unit)
            owner.await()
            joiner.await()
        }

    @Test
    fun `given a manual run then every progress update keeps the flag until it ends`() =
        runTest {
            val gate = CompletableDeferred<Unit>()
            val secondUpdate = CompletableDeferred<Unit>()
            val seen = mutableListOf<SyncStatus>()
            val engine =
                SyncRunner { _, status ->
                    status(setOf(HealthDataType.STEPS))
                    gate.await()
                    status(setOf(HealthDataType.SLEEP))
                    secondUpdate.complete(Unit)
                    SyncReport(SyncTrigger.MANUAL, Instant.EPOCH, Instant.EPOCH, emptyMap())
                }
            val coordinator = coordinator(engine)

            val run = async { coordinator.sync(SyncTrigger.MANUAL, userRequested = true) { seen += it } }
            advanceUntilIdle()
            gate.complete(Unit)
            secondUpdate.await()
            run.await()

            // The engine reports its pending set more than once; every running update keeps the flag.
            assertTrue(seen.running().size >= 2)
            assertTrue(seen.running().all { it.userRequested })
            assertIs<SyncStatus.Idle>(coordinator.status.value)
        }

    @Test
    fun `given a manual run finished then the next automatic run starts without the flag`() =
        runTest {
            val seen = mutableListOf<SyncStatus>()
            val coordinator = coordinator(Engine())

            coordinator.sync(SyncTrigger.MANUAL, userRequested = true)
            coordinator.sync(SyncTrigger.FOREGROUND) { seen += it }

            assertTrue(seen.running().isNotEmpty())
            assertTrue(seen.running().none { it.userRequested })
        }

    @Test
    fun `given a manual run that fails then the failure does not carry the flag`() =
        runTest {
            val engine = Engine().apply { failWith = IllegalStateException("boom") }
            val coordinator = coordinator(engine)

            runCatching { coordinator.sync(SyncTrigger.MANUAL, userRequested = true) }

            // A failure is not a running status, so the flag it no longer owns cannot leak onward.
            assertIs<SyncStatus.Failed>(coordinator.status.value)
            engine.failWith = null
            coordinator.sync(SyncTrigger.FOREGROUND)
            assertIs<SyncStatus.Idle>(coordinator.status.value)
        }

    @Test
    fun `given a manual run cancelled by its caller then the status leaves Running`() =
        runTest {
            val coordinator =
                SyncCoordinator(
                    runner = { _, _ -> awaitCancellation() },
                    clock = clock,
                    throttleWindow = Duration.ofMinutes(5),
                    lastRunAtEpochMs = { null },
                )
            val caller = launch { coordinator.sync(SyncTrigger.MANUAL, userRequested = true) }
            advanceUntilIdle()

            caller.cancel()
            advanceUntilIdle()

            assertIs<SyncStatus.Idle>(coordinator.status.value)
        }
}
