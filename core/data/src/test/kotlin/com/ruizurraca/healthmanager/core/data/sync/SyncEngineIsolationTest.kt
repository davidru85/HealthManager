package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * Two engine guarantees the spec names: a failure in one type does not abort the others, and a
 * recompute cannot interleave with a full sync on the same dirty days.
 */
class SyncEngineIsolationTest {
    private class FakeSyncer(
        override val type: HealthDataType,
        val fails: Boolean = false,
        val gate: CompletableDeferred<Unit>? = null,
        val onStart: () -> Unit = {},
    ) : TypeSyncer {
        override val requiredPermissions: Set<String> = emptySet()

        override suspend fun readWindow(window: com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow) = Unit

        override suspend fun sync(trigger: String): com.ruizurraca.healthmanager.core.model.TypeSyncResult {
            onStart()
            gate?.await()
            if (fails) throw SyncRunFailure(com.ruizurraca.healthmanager.core.model.SyncFailure.Transient)
            return com.ruizurraca.healthmanager.core.model.TypeSyncResult
                .Synced(0, 0, 0)
        }
    }

    private fun engine(
        syncers: List<TypeSyncer>,
        order: List<HealthDataType>,
    ) = SyncEngine(
        syncers = syncers,
        clock = java.time.Clock.fixed(java.time.Instant.EPOCH, java.time.ZoneOffset.UTC),
        permissions = { emptySet() },
        availability = { true },
        order = order,
    )

    @Test
    fun `given steps fails then the other types still run`() =
        runTest {
            val steps = FakeSyncer(HealthDataType.STEPS, fails = true)
            val sleep = FakeSyncer(HealthDataType.SLEEP)
            val engine = engine(listOf(steps, sleep), listOf(HealthDataType.STEPS, HealthDataType.SLEEP))

            val report = engine.syncAll("manual")

            assertThat(
                report.results[HealthDataType.SLEEP],
            ).isEqualTo(
                com.ruizurraca.healthmanager.core.model.TypeSyncResult
                    .Synced(0, 0, 0),
            )
            assertThat(
                report.results[HealthDataType.STEPS],
            ).isEqualTo(
                com.ruizurraca.healthmanager.core.model.TypeSyncResult.Failed(
                    com.ruizurraca.healthmanager.core.model.SyncFailure.Transient,
                ),
            )
        }

    @Test
    fun `given a cancellation then it propagates instead of being swallowed`() =
        runTest {
            val cancelling =
                object : TypeSyncer {
                    override val type: HealthDataType = HealthDataType.STEPS
                    override val requiredPermissions: Set<String> = emptySet()

                    override suspend fun readWindow(
                        window: com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow,
                    ) = Unit

                    override suspend fun sync(trigger: String) = throw kotlinx.coroutines.CancellationException("stop")
                }
            val engine = engine(listOf(cancelling), listOf(HealthDataType.STEPS))

            val outcome = runCatching { engine.syncAll("manual") }

            kotlin.test.assertTrue(outcome.exceptionOrNull() is kotlinx.coroutines.CancellationException)
        }

    @Test
    fun `given a recompute during a sync then it waits for the run to finish`() =
        runTest {
            val started = CompletableDeferred<Unit>()
            val gate = CompletableDeferred<Unit>()
            var recomputeEntered = false
            val steps =
                FakeSyncer(
                    HealthDataType.STEPS,
                    gate = gate,
                    onStart = { started.complete(Unit) },
                )
            val engine = engine(listOf(steps), listOf(HealthDataType.STEPS))

            val full = async { engine.syncAll("manual") }
            started.await()
            val recompute =
                async {
                    engine.recompute(HealthDataType.STEPS)
                    recomputeEntered = true
                }
            // The recompute must not enter while the full run holds the lock.
            assertThat(recomputeEntered).isEqualTo(false)
            gate.complete(Unit)
            full.await()
            recompute.await()

            assertThat(recomputeEntered).isEqualTo(true)
        }

    @Test
    fun `given no syncer for a type then recompute fails instead of silently doing nothing`() =
        runTest {
            val engine = engine(listOf(FakeSyncer(HealthDataType.STEPS)), listOf(HealthDataType.STEPS))

            val outcome = runCatching { engine.recompute(HealthDataType.SLEEP) }

            kotlin.test.assertTrue(outcome.isFailure)
        }
}
