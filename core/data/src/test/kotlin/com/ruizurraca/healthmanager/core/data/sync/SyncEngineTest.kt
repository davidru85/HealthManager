package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SyncEngineTest {
    private class Syncer(
        override val type: HealthDataType,
        override val requiredPermissions: Set<String> = emptySet(),
        val calls: MutableList<String> = mutableListOf(),
    ) : TypeSyncer {
        override suspend fun sync(trigger: String): com.ruizurraca.healthmanager.core.model.TypeSyncResult {
            calls += "$type:$trigger"
            return com.ruizurraca.healthmanager.core.model.TypeSyncResult
                .Synced(0, 0, 0)
        }

        override suspend fun readWindow(window: com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow) = Unit
    }

    private fun engine(
        syncers: List<TypeSyncer>,
        granted: Set<String> = emptySet(),
        available: Boolean = true,
    ) = SyncEngine(
        syncers = syncers,
        clock = java.time.Clock.fixed(java.time.Instant.EPOCH, java.time.ZoneOffset.UTC),
        permissions = { granted },
        availability = { available },
        order = SYNC_ORDER,
    )

    @Test
    fun `given several types when syncing then they run in the canonical order`() =
        runTest {
            val steps = Syncer(HealthDataType.STEPS)
            val sleep = Syncer(HealthDataType.SLEEP)
            val engine = engine(listOf(sleep, steps))

            engine.syncAll("manual")

            assertEquals(SYNC_ORDER.map { it }, engine.order)
            assertTrue(steps.calls.isNotEmpty() && sleep.calls.isNotEmpty())
        }

    @Test
    fun `given health connect unavailable when syncing then nothing runs`() =
        runTest {
            val steps = Syncer(HealthDataType.STEPS)
            val engine = engine(listOf(steps), available = false)

            val report = engine.syncAll("manual")

            assertEquals(emptyList(), steps.calls)
            assertEquals(
                com.ruizurraca.healthmanager.core.model.TypeSyncResult.Skipped(
                    com.ruizurraca.healthmanager.core.model.SkipReason.UNAVAILABLE,
                ),
                report.results[HealthDataType.STEPS],
            )
        }

    @Test
    fun `given a required permission missing then that type is skipped and the rest run`() =
        runTest {
            val steps = Syncer(HealthDataType.STEPS, requiredPermissions = setOf("READ_STEPS"))
            val sleep = Syncer(HealthDataType.SLEEP)
            val engine = engine(listOf(steps, sleep), granted = emptySet())

            engine.syncAll("manual")

            assertEquals(emptyList(), steps.calls)
            assertTrue(sleep.calls.isNotEmpty())
        }

    @Test
    fun `given the required permission then the type runs`() =
        runTest {
            val steps = Syncer(HealthDataType.STEPS, requiredPermissions = setOf("READ_STEPS"))
            val engine = engine(listOf(steps), granted = setOf("READ_STEPS"))

            engine.syncAll("manual")

            assertTrue(steps.calls.isNotEmpty())
        }

    @Test
    fun `given registered types when asking then they derive from the runners`() =
        runTest {
            val engine = engine(listOf(Syncer(HealthDataType.STEPS), Syncer(HealthDataType.SLEEP)))

            assertEquals(setOf(HealthDataType.STEPS, HealthDataType.SLEEP), engine.registeredTypes)
        }

    @Test
    fun `given an unregistered type when recomputing then it throws`() =
        runTest {
            val engine = engine(listOf(Syncer(HealthDataType.STEPS)))

            assertFailsWith<IllegalArgumentException> { engine.recompute(HealthDataType.SLEEP) }
        }

    @Test
    fun `given a registered type when recomputing then only that runner is asked`() =
        runTest {
            val steps = Syncer(HealthDataType.STEPS)
            val sleep = Syncer(HealthDataType.SLEEP)
            val engine = engine(listOf(steps, sleep))

            engine.recompute(HealthDataType.STEPS)

            assertTrue(steps.calls.any { it.startsWith("STEPS:") })
            assertEquals(emptyList(), sleep.calls)
        }

    @Test
    fun `given two concurrent triggers then the runs do not interleave`() =
        runTest {
            val overlap = mutableListOf<String>()
            var active = 0
            val syncer =
                object : TypeSyncer {
                    override val type = HealthDataType.STEPS
                    override val requiredPermissions = emptySet<String>()

                    override suspend fun readWindow(
                        window: com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow,
                    ) = Unit

                    override suspend fun sync(trigger: String): com.ruizurraca.healthmanager.core.model.TypeSyncResult {
                        active++
                        if (active > 1) overlap += "overlap"
                        kotlinx.coroutines.delay(10)
                        active--
                        return com.ruizurraca.healthmanager.core.model.TypeSyncResult
                            .Synced(0, 0, 0)
                    }
                }
            val engine = engine(listOf(syncer))

            val a = launch { engine.syncAll("a") }
            val b = launch { engine.syncAll("b") }
            a.join()
            b.join()

            assertEquals(emptyList(), overlap)
        }

    @Test
    fun `given no steps permission when syncAll then the STEPS state is marked permission missing`() =
        runTest {
            val skipped = mutableListOf<HealthDataType>()
            val present = mutableListOf<HealthDataType>()
            val engine =
                SyncEngine(
                    syncers = listOf(Syncer(HealthDataType.STEPS, requiredPermissions = setOf("READ_STEPS"))),
                    clock = java.time.Clock.fixed(java.time.Instant.EPOCH, java.time.ZoneOffset.UTC),
                    permissions = { emptySet() },
                    availability = { true },
                    order = SYNC_ORDER,
                    onPermissionSkipped = { skipped += it },
                    onPermissionPresent = { present += it },
                )

            engine.syncAll("manual")

            // The cards read this flag from Room; without it a revoked type looked healthy.
            assertEquals(listOf(HealthDataType.STEPS), skipped)
            assertTrue(present.isEmpty())
        }

    @Test
    fun `given the permission back when syncAll then the flag is cleared before the run`() =
        runTest {
            val order = mutableListOf<String>()
            val engine =
                SyncEngine(
                    syncers = listOf(Syncer(HealthDataType.STEPS, requiredPermissions = setOf("READ_STEPS"))),
                    clock = java.time.Clock.fixed(java.time.Instant.EPOCH, java.time.ZoneOffset.UTC),
                    permissions = { setOf("READ_STEPS") },
                    availability = { true },
                    order = SYNC_ORDER,
                    onPermissionPresent = { order += "present:$it" },
                )

            engine.syncAll("manual")

            assertEquals(listOf("present:STEPS"), order)
        }
}
