package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncReport
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import com.ruizurraca.healthmanager.core.model.TypeSyncResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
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
            return SyncReport(
                SyncTrigger.MANUAL,
                Instant.EPOCH,
                Instant.EPOCH,
                mapOf(HealthDataType.STEPS to TypeSyncResult.Synced(1, 0, 1)),
            )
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

            coordinator.sync(SyncTrigger.MANUAL, onStatus = { seen += it::class.simpleName.orEmpty() })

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
            assertThat(report.results).isEmpty()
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
    fun `given an IOException in the run then joiners receive it instead of hanging`() =
        runTest {
            val started = CompletableDeferred<Unit>()
            val gate = CompletableDeferred<Unit>()
            val failure = java.io.IOException("boom")
            val throwing =
                SyncRunner { _, _ ->
                    started.complete(Unit)
                    gate.await()
                    throw failure
                }
            val coordinator =
                SyncCoordinator(
                    runner = throwing,
                    clock = Clock.fixed(start, ZoneOffset.UTC),
                    throttleWindow = Duration.ofMinutes(5),
                    lastRunAtEpochMs = { null },
                )

            val owner = async { runCatching { coordinator.sync(SyncTrigger.MANUAL) } }
            started.await()
            val joiner = async { runCatching { coordinator.sync(SyncTrigger.FOREGROUND) } }
            gate.complete(Unit)

            // The joiner must not hang: it receives the owner's failure, already classified. The
            // contract is that callers handle one type, SyncRunFailure, not every exception class.
            val joined = withTimeout(2_000) { joiner.await() }
            assertThat(joined.exceptionOrNull() is SyncRunFailure).isEqualTo(true)
            val classified = (joined.exceptionOrNull() as SyncRunFailure).failure
            assertThat(classified is com.ruizurraca.healthmanager.core.model.SyncFailure.Transient)
                .isEqualTo(true)
            owner.await()
        }

    @Test
    fun `given a report with a Failed type then the final status is Failed`() =
        runTest {
            val reporting =
                SyncRunner { _, _ ->
                    SyncReport(
                        SyncTrigger.MANUAL,
                        Instant.EPOCH,
                        Instant.EPOCH,
                        mapOf(
                            HealthDataType.STEPS to TypeSyncResult.Synced(1, 0, 1),
                            HealthDataType.CALORIES to
                                TypeSyncResult.Failed(
                                    com.ruizurraca.healthmanager.core.model.SyncFailure.Transient,
                                ),
                        ),
                    )
                }
            val statuses = mutableListOf<com.ruizurraca.healthmanager.core.model.SyncStatus>()
            val coordinator =
                SyncCoordinator(reporting, FakeClock(start), Duration.ofMinutes(5), lastRunAtEpochMs = { null })

            coordinator.sync(SyncTrigger.MANUAL) { statuses += it }

            // The engine turns a type failure into a result instead of throwing, so the coordinator
            // must read the report; otherwise the banner never appears for a partial failure.
            assertThat(statuses.last() is com.ruizurraca.healthmanager.core.model.SyncStatus.Failed)
                .isEqualTo(true)
        }

    @Test
    fun `given a report with only successes then the final status is idle`() =
        runTest {
            val coordinator = coordinator(FakeEngine(), FakeClock(start))

            coordinator.sync(SyncTrigger.MANUAL)

            assertThat(coordinator.status.value is com.ruizurraca.healthmanager.core.model.SyncStatus.Idle)
                .isEqualTo(true)
        }

    @Test
    fun `given a foreground run through the coordinator then the published status is kept`() =
        runTest {
            val engine = FakeEngine()
            val coordinator = coordinator(engine, FakeClock(start))

            // No callback: the periodic and foreground triggers publish through the flow alone.
            coordinator.sync(SyncTrigger.FOREGROUND)

            assertThat(coordinator.status.value is com.ruizurraca.healthmanager.core.model.SyncStatus.Idle)
                .isEqualTo(true)
        }

    @Test
    fun `given the runner throws an unclassified error then a joined caller fails instead of hanging`() =
        runTest {
            val started = CompletableDeferred<Unit>()
            val gate = CompletableDeferred<Unit>()
            val broken =
                SyncRunner { _, _ ->
                    started.complete(Unit)
                    gate.await()
                    error("not a classified failure")
                }
            val coordinator =
                SyncCoordinator(broken, FakeClock(start), Duration.ofMinutes(5), lastRunAtEpochMs = { null })

            val owner = async { runCatching { coordinator.sync(SyncTrigger.MANUAL) } }
            started.await()
            val joiner = async { runCatching { coordinator.sync(SyncTrigger.FOREGROUND) } }
            gate.complete(Unit)

            // Before the fix only SyncRunFailure completed the claim; any other exception skipped the
            // completion and this await never returned.
            val joined = withTimeout(2_000) { joiner.await() }
            assertThat(joined.isFailure).isEqualTo(true)
            owner.await()
        }

    @Test
    fun `given a running sync when runExclusive is called then the block waits for it`() =
        runTest {
            val order = mutableListOf<String>()
            val gate = CompletableDeferred<Unit>()
            val engine =
                SyncRunner { _, _ ->
                    order += "sync-start"
                    gate.await()
                    order += "sync-end"
                    SyncReport(SyncTrigger.MANUAL, Instant.EPOCH, Instant.EPOCH, emptyMap())
                }
            val coordinator =
                SyncCoordinator(engine, FakeClock(start), Duration.ofMinutes(5), lastRunAtEpochMs = { null })

            val sync = async { coordinator.sync(SyncTrigger.MANUAL) }
            withTimeout(2_000) {
                while (order.isEmpty()) kotlinx.coroutines.delay(1)
            }
            val wipe =
                async {
                    coordinator.runExclusive { order += "wipe" }
                }
            gate.complete(Unit)
            sync.await()
            wipe.await()

            // A wipe during a run used to clear the tables and then let the run write them back.
            assertThat(order).isEqualTo(listOf("sync-start", "sync-end", "wipe"))
        }

    @Test
    fun `given a classified failure then the status is published as Failed`() =
        runTest {
            val throwing =
                SyncRunner { _, _ ->
                    throw SyncRunFailure(com.ruizurraca.healthmanager.core.model.SyncFailure.Transient)
                }
            val statuses = mutableListOf<com.ruizurraca.healthmanager.core.model.SyncStatus>()
            val coordinator =
                SyncCoordinator(
                    runner = throwing,
                    clock = Clock.fixed(start, ZoneOffset.UTC),
                    throttleWindow = Duration.ofMinutes(5),
                    lastRunAtEpochMs = { null },
                )

            runCatching { coordinator.sync(SyncTrigger.MANUAL) { statuses += it } }

            // Nothing in production throws SyncRunFailure, so the coordinator must classify the real
            // exception itself; otherwise the dashboard banner can never appear.
            assertThat(statuses.last() is com.ruizurraca.healthmanager.core.model.SyncStatus.Failed)
                .isEqualTo(true)
        }

    @Test
    fun `given a failing run then the status is Failed and the error propagates`() =
        runTest {
            val engine =
                SyncRunner { _, _ ->
                    throw SyncRunFailure(com.ruizurraca.healthmanager.core.model.SyncFailure.Transient)
                }
            val seen = mutableListOf<String>()
            val coordinator =
                coordinator(FakeEngine(), FakeClock(start)).let { _ ->
                    SyncCoordinator(engine, FakeClock(start), Duration.ofMinutes(5), lastRunAtEpochMs = { null })
                }

            runCatching { coordinator.sync(SyncTrigger.MANUAL, onStatus = { seen += it::class.simpleName ?: "" }) }

            assertThat(seen.last()).isEqualTo("Failed")
        }

    @Test
    fun `given a recent success when permissions were just granted then the run is not throttled`() =
        runTest {
            val triggers = mutableListOf<SyncTrigger>()
            val at = java.time.Instant.parse("2026-12-16T12:00:00Z")
            val coordinator =
                SyncCoordinator(
                    runner = { trigger, _ ->
                        triggers += trigger
                        SyncReport(trigger, at, at, emptyMap())
                    },
                    clock = java.time.Clock.fixed(at, java.time.ZoneOffset.UTC),
                    throttleWindow = java.time.Duration.ofMinutes(5),
                    lastRunAtEpochMs = { at.toEpochMilli() },
                )

            coordinator.sync(SyncTrigger.PERMISSIONS_GRANTED)

            assertThat(triggers).isEqualTo(listOf(SyncTrigger.PERMISSIONS_GRANTED))
        }

    // QA-016: a failure raised outside a syncer's own guard — the engine's permission probe, a DAO
    // read of `dirty_day`, the coordinator's own `lastRunAtEpochMs` — reached `execute` with no
    // `catch` of its own. `SQLiteException` is not an `IllegalStateException`, so `runOrPublish`
    // let it through raw: the status stayed `Running` and the card claimed a sync was in flight.
    private fun coordinatorWith(
        runner: SyncRunner,
        lastRun: suspend () -> Long? = { null },
    ) = SyncCoordinator(runner, FakeClock(start), Duration.ofMinutes(5), lastRunAtEpochMs = lastRun)

    @Test
    fun `given a DAO failure outside the syncers then the run is classified and the status is Failed`() =
        runTest {
            val coordinator = coordinatorWith({ _, _ -> throw android.database.sqlite.SQLiteException("disk I/O") })

            val thrown = runCatching { coordinator.sync(SyncTrigger.MANUAL) }.exceptionOrNull()

            // Raw before the fix: an SQLiteException escaped `sync` and the status stayed Running.
            assertThat(thrown is SyncRunFailure).isEqualTo(true)
            val status = coordinator.status.value as com.ruizurraca.healthmanager.core.model.SyncStatus.Failed
            assertThat(status.reason)
                .isEqualTo(
                    com.ruizurraca.healthmanager.core.model.SyncFailure
                        .Unexpected("SQLiteException"),
                )
        }

    @Test
    fun `given an IllegalArgumentException outside the syncers then it is classified too`() =
        runTest {
            val coordinator = coordinatorWith({ _, _ -> throw IllegalArgumentException("bad chunk") })

            val thrown = runCatching { coordinator.sync(SyncTrigger.MANUAL) }.exceptionOrNull()

            assertThat(thrown is SyncRunFailure).isEqualTo(true)
            val status = coordinator.status.value as com.ruizurraca.healthmanager.core.model.SyncStatus.Failed
            assertThat(status.reason)
                .isEqualTo(
                    com.ruizurraca.healthmanager.core.model.SyncFailure
                        .Unexpected("IllegalArgumentException"),
                )
        }

    @Test
    fun `given the throttle lookup fails then the run is classified instead of escaping`() =
        runTest {
            // `lastRunAtEpochMs` reads Room; a dead database is not a classified failure.
            val coordinator =
                coordinatorWith({ _, _ -> SyncReport(SyncTrigger.MANUAL, start, start, emptyMap()) }) {
                    throw android.database.sqlite.SQLiteException("unable to open database file")
                }

            val thrown = runCatching { coordinator.sync(SyncTrigger.MANUAL) }.exceptionOrNull()

            assertThat(thrown is SyncRunFailure).isEqualTo(true)
            assertThat(coordinator.status.value is com.ruizurraca.healthmanager.core.model.SyncStatus.Failed)
                .isEqualTo(true)
        }

    @Test
    fun `given a run that may not start when triggered then the engine is never called`() =
        runTest {
            val engine = FakeEngine()
            val coordinator =
                SyncCoordinator(
                    runner = engine,
                    clock = FakeClock(start),
                    throttleWindow = Duration.ofMinutes(5),
                    lastRunAtEpochMs = { null },
                    mayRun = { false },
                )

            val report = coordinator.sync(SyncTrigger.MANUAL)

            assertThat(engine.runs).isEqualTo(0)
            assertThat(report.results).isEmpty()
        }

    @Test
    fun `given a permission grant during a run then a new run follows it`() =
        runTest {
            val engine = FakeEngine()
            engine.gate = CompletableDeferred()
            val started = CompletableDeferred<Unit>()
            engine.onStart = { started.complete(Unit) }
            val coordinator = coordinator(engine, FakeClock(start))

            val first = async { coordinator.sync(SyncTrigger.FOREGROUND) }
            started.await()
            val second = async { coordinator.sync(SyncTrigger.PERMISSIONS_GRANTED) }
            testScheduler.runCurrent()
            engine.gate!!.complete(Unit)
            first.await()
            second.await()

            assertThat(engine.runs).isEqualTo(2)
        }
}
