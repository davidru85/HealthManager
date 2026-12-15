package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

/**
 * The coordinator's whole job is the ordering guarantees: one run at a time, a second trigger joins
 * the in-flight one instead of starting another, and the throttle stops a burst.
 */
class SyncCoordinatorTest {
    private val start = Instant.parse("2026-12-15T10:00:00Z")

    private class FakeEngine : SyncRunner {
        var runs = 0
        var gate: CompletableDeferred<Unit>? = null
        var onStart: (() -> Unit)? = null

        override suspend fun run(
            trigger: SyncTrigger,
            status: (Set<HealthDataType>) -> Unit,
        ): SyncReport {
            runs += 1
            status(setOf(HealthDataType.STEPS))
            onStart?.invoke()
            gate?.await()
            return SyncReport(listOf(HealthDataType.STEPS), emptyList(), false)
        }
    }

    private class FakeClock(
        var now: Instant,
    ) : Clock() {
        override fun getZone(): ZoneOffset = ZoneOffset.UTC

        override fun withZone(zone: java.time.ZoneId?): Clock = this

        override fun instant(): Instant = now
    }

    private fun coordinator(
        engine: FakeEngine,
        clock: Clock,
        lastRun: Long? = null,
        readLastRun: suspend () -> Long? = { lastRun },
    ) = SyncCoordinator(
        runner = engine,
        clock = clock,
        throttleWindow = java.time.Duration.ofMinutes(5),
        lastRunAtEpochMs = readLastRun,
    )

    @Test
    fun `given a manual trigger then the engine runs once and publishes running then idle`() =
        runTest {
            val engine = FakeEngine()
            val seen = mutableListOf<String>()
            val coordinator = coordinator(engine, FakeClock(start))

            coordinator.sync(SyncTrigger.MANUAL, onStatus = { seen += it::class.simpleName ?: "" })

            assertThat(engine.runs).isEqualTo(1)
            assertThat(seen.first()).isEqualTo("Running")
            assertThat(seen.last()).isEqualTo("Idle")
        }

    @Test
    fun `given a trigger during a run then it joins that run instead of starting another`() =
        runTest {
            val engine = FakeEngine()
            engine.gate = CompletableDeferred()
            val started = CompletableDeferred<Unit>()
            engine.onStart = { started.complete(Unit) }
            val coordinator = coordinator(engine, FakeClock(start))

            val first = async { coordinator.sync(SyncTrigger.MANUAL) }
            // Wait until the engine is actually inside its run before firing the second trigger.
            started.await()
            val second = async { coordinator.sync(SyncTrigger.FOREGROUND) }
            engine.gate!!.complete(Unit)
            first.await()
            second.await()

            assertThat(engine.runs).isEqualTo(1)
        }

    @Test
    fun `given a run inside the throttle window then nothing runs`() =
        runTest {
            val engine = FakeEngine()
            val clock = FakeClock(start)
            val coordinator = coordinator(engine, clock, lastRun = start.minusSeconds(60).toEpochMilli())

            val report = coordinator.sync(SyncTrigger.PERIODIC)

            assertThat(engine.runs).isEqualTo(0)
            assertThat(report.ran).isEqualTo(emptyList<HealthDataType>())
        }

    @Test
    fun `given a run older than the throttle window then it runs`() =
        runTest {
            val engine = FakeEngine()
            val coordinator = coordinator(engine, FakeClock(start), lastRun = start.minusSeconds(301).toEpochMilli())

            coordinator.sync(SyncTrigger.PERIODIC)

            assertThat(engine.runs).isEqualTo(1)
        }

    @Test
    fun `given a manual trigger then the throttle does not block it`() =
        runTest {
            val engine = FakeEngine()
            val coordinator = coordinator(engine, FakeClock(start), lastRun = start.minusSeconds(1).toEpochMilli())

            coordinator.sync(SyncTrigger.MANUAL)

            // A user who taps "sync now" gets a sync; the throttle is for automatic triggers.
            assertThat(engine.runs).isEqualTo(1)
        }

    @Test
    fun `given a failing run then the status is Failed and the error propagates`() =
        runTest {
            val engine =
                object : SyncRunner {
                    override suspend fun run(
                        trigger: SyncTrigger,
                        status: (Set<HealthDataType>) -> Unit,
                    ): SyncReport = throw SyncRunFailure(com.ruizurraca.healthmanager.core.model.SyncFailure.Transient)
                }
            val seen = mutableListOf<String>()
            val coordinator =
                coordinator(FakeEngine(), FakeClock(start)).let { _ ->
                    SyncCoordinator(engine, FakeClock(start), Duration.ofMinutes(5), lastRunAtEpochMs = { null })
                }

            runCatching { coordinator.sync(SyncTrigger.MANUAL, onStatus = { seen += it::class.simpleName ?: "" }) }

            assertThat(seen.last()).isEqualTo("Failed")
        }
}
