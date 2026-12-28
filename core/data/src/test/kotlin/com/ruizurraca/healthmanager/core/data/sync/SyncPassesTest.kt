package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.data.sync.steps.StepsSyncer
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.RoomTransactionRunner
import com.ruizurraca.healthmanager.core.database.StepsChangeApplier
import com.ruizurraca.healthmanager.core.healthconnect.HealthPermissions
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypeSyncResult
import com.ruizurraca.healthmanager.core.testing.TestDates
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.ZoneId
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * ADR-031: before any import block, every permitted type is read from the start of the local day to
 * now, without moving the changes token and without writing an import cursor. Without the token rule
 * a today read would silently absorb the changes of the import that follows it.
 */
@RunWith(RobolectricTestRunner::class)
class SyncPassesTest {
    private val zone = ZoneId.of("UTC")
    private val recentReads =
        com.ruizurraca.healthmanager.core.testing.fakes
            .FakeRecentReadStore()
    private var historyGranted = false

    private fun rig(grantAll: Boolean = true): EngineTestRig {
        val rig = EngineTestRig()
        if (grantAll) {
            rig.fake.grants = HealthDataType.entries.flatMap { HealthPermissions.required(it) }.toSet()
        }
        return rig
    }

    /** The real steps runner over the rig's Room; its window requests are recorded by the rig. */
    private fun stepsSyncer(rig: EngineTestRig): StepsSyncer =
        StepsSyncer(
            dataSource = rig.dataSource,
            store = SyncStateStore(rig.databaseAccess),
            applyPage = { page, cursor -> applier(rig.database).apply(page, cursor = cursor) },
            drainDays = { days ->
                rig.database.dirtyDayDao().remove(HealthDataType.STEPS, days)
                days.size
            },
            mapper = SyncExceptionMapper(SyncLogger { }),
            clock = rig.clock,
            zone = { zone },
            historyRange = { java.time.Duration.ofDays(30) },
            historyGranted = { false },
        )

    private fun applier(database: HealthDatabase) =
        StepsChangeApplier(
            transactionRunner = RoomTransactionRunner(database),
            stepsDao = database.stepsDao(),
            dirtyDayDao = database.dirtyDayDao(),
            syncStateDao = database.syncStateDao(),
            nowEpochMs = { TestDates.NOW.toEpochMilli() },
        )

    private fun passes(
        rig: EngineTestRig,
        syncers: List<TypeSyncer>,
        granted: Set<String>,
    ): SyncPasses =
        SyncPasses(
            engine =
                SyncEngine(
                    syncers = syncers,
                    clock = rig.clock,
                    permissions = { granted },
                    availability = { true },
                ),
            clock = rig.clock,
            zone = { zone },
            recentReads = recentReads,
            syncState = SyncStateStore(rig.databaseAccess),
            historyGranted = { historyGranted },
        )

    private fun stepsOnly(rig: EngineTestRig) = listOf(stepsSyncer(rig))

    @Test
    fun `given six types when today is read then the window starts at local midnight and ends now`() =
        runTest {
            rig().use { rig ->
                val granted = HealthDataType.entries.flatMap { HealthPermissions.required(it) }.toSet()
                val syncers =
                    HealthDataType.entries.map { type ->
                        RecordingSyncer(type, HealthPermissions.required(type))
                    }

                passes(rig, syncers, granted).today()

                assertEquals(HealthDataType.entries.toSet(), syncers.map { it.type }.toSet())
                syncers.forEach { syncer ->
                    val window = syncer.windows.single()
                    assertEquals(TestDates.TODAY.atStartOfDay(zone).toInstant(), window.start)
                    assertEquals(rig.clock.instant(), window.end)
                }
            }
        }

    @Test
    fun `given a type never imported when today is read then a token exists and no cursor is written`() =
        runTest {
            rig().use { rig ->
                val granted = HealthPermissions.required(HealthDataType.STEPS)

                passes(rig, stepsOnly(rig), granted).today()

                val state = rig.database.syncStateDao().get(HealthDataType.STEPS)
                assertNotNull(state?.changesToken)
                assertNull(state?.importWindowStartEpochMs)
                assertNull(state?.initialSyncCompletedAtEpochMs)
            }
        }

    @Test
    fun `given a stored token when today is read then the token does not change`() =
        runTest {
            rig().use { rig ->
                val store = SyncStateStore(rig.databaseAccess)
                store.saveToken(
                    HealthDataType.STEPS,
                    "stored-token",
                    TestDates.NOW,
                    setOf(com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass.STEPS),
                )
                val granted = HealthPermissions.required(HealthDataType.STEPS)

                passes(rig, stepsOnly(rig), granted).today()

                assertEquals(
                    "stored-token",
                    rig.database
                        .syncStateDao()
                        .get(HealthDataType.STEPS)
                        ?.changesToken,
                )
            }
        }

    @Test
    fun `given today read twice then the database is identical`() =
        runTest {
            rig().use { rig ->
                rig.insert(listOf(aStepsRecordToday()))
                val granted = HealthPermissions.required(HealthDataType.STEPS)
                val readOnce = passes(rig, stepsOnly(rig), granted)
                readOnce.today()
                val first = rig.snapshot()

                readOnce.today()

                assertEquals(first, rig.snapshot())
            }
        }

    @Test
    fun `given one type failing when today is read then the others are stored`() =
        runTest {
            rig().use { rig ->
                val granted =
                    HealthPermissions.required(HealthDataType.STEPS) +
                        HealthPermissions.required(HealthDataType.SLEEP)
                val failing =
                    RecordingSyncer(HealthDataType.SLEEP, emptySet(), failWith = IllegalStateException("boom"))
                val syncers = listOf(stepsSyncer(rig), failing)

                passes(rig, syncers, granted).today()

                // The steps read ran after (or beside, in order) the failure and still applied its page.
                assertEquals(1, rig.counters.readPages)
            }
        }

    @Test
    fun `given no permission for a type when today is read then it is not read`() =
        runTest {
            rig().use { rig ->
                val granted = emptySet<String>()
                val syncers = stepsOnly(rig)

                passes(rig, syncers, granted).today()

                assertEquals(0, rig.counters.readPages)
                assertNull(
                    rig.database
                        .syncStateDao()
                        .get(HealthDataType.STEPS)
                        ?.changesToken,
                )
            }
        }

    @Test
    fun `given records today when the window is read then they are stored and the day is recomputed`() =
        runTest {
            rig().use { rig ->
                rig.insert(listOf(aStepsRecordToday()))
                val granted = HealthPermissions.required(HealthDataType.STEPS)
                val syncer = stepsSyncer(rig)
                val window = TimeWindow(TestDates.TODAY.atStartOfDay(zone).toInstant(), rig.clock.instant())

                syncer.readWindow(window)

                assertEquals(1, rig.database.stepsDao().countRecords())
                assertEquals(
                    0,
                    rig.database
                        .dirtyDayDao()
                        .pending(HealthDataType.STEPS)
                        .size,
                )
            }
        }

    /** Marks the type as imported, which is the gate the recent pass uses. */
    private suspend fun markImported(
        rig: EngineTestRig,
        type: HealthDataType,
    ) {
        SyncStateStore(rig.databaseAccess).markInitialCompleted(type, TestDates.NOW.minusSeconds(86_400))
    }

    private fun recentPasses(
        rig: EngineTestRig,
        syncers: List<TypeSyncer>,
    ): SyncPasses =
        SyncPasses(
            engine =
                SyncEngine(
                    syncers = syncers,
                    clock = rig.clock,
                    permissions = { HealthPermissions.required(HealthDataType.STEPS) },
                    availability = { true },
                ),
            clock = rig.clock,
            zone = { zone },
            recentReads = recentReads,
            syncState = SyncStateStore(rig.databaseAccess),
            historyGranted = { historyGranted },
        )

    @Test
    fun `given an imported type when recent runs then the window covers the previous thirty days`() =
        runTest {
            rig().use { rig ->
                historyGranted = true
                markImported(rig, HealthDataType.STEPS)
                val syncer = RecordingSyncer(HealthDataType.STEPS, emptySet())

                recentPasses(rig, listOf(syncer)).recent()

                val window = syncer.windows.single()
                assertEquals(TestDates.TODAY.atStartOfDay(zone).toInstant(), window.end)
                assertEquals(
                    TestDates.TODAY
                        .minusDays(30)
                        .atStartOfDay(zone)
                        .toInstant(),
                    window.start,
                )
            }
        }

    @Test
    fun `given recent already ran today when it runs again then nothing is read`() =
        runTest {
            rig().use { rig ->
                markImported(rig, HealthDataType.STEPS)
                val syncer = RecordingSyncer(HealthDataType.STEPS, emptySet())
                val passes = recentPasses(rig, listOf(syncer))

                passes.recent()
                passes.recent()

                assertEquals(1, syncer.windows.size)
            }
        }

    @Test
    fun `given the next day when recent runs then it reads again`() =
        runTest {
            rig().use { rig ->
                markImported(rig, HealthDataType.STEPS)
                val syncer = RecordingSyncer(HealthDataType.STEPS, emptySet())
                val passes = recentPasses(rig, listOf(syncer))
                passes.recent()

                rig.advanceClock(java.time.Duration.ofDays(1))
                passes.recent()

                assertEquals(2, syncer.windows.size)
            }
        }

    @Test
    fun `given a failed read when recent runs again the same day then it retries`() =
        runTest {
            rig().use { rig ->
                markImported(rig, HealthDataType.STEPS)
                val failing =
                    RecordingSyncer(HealthDataType.STEPS, emptySet(), failWith = IllegalStateException("boom"))
                recentPasses(rig, listOf(failing)).recent()

                val working = RecordingSyncer(HealthDataType.STEPS, emptySet())
                recentPasses(rig, listOf(working)).recent()

                assertEquals(1, working.windows.size)
            }
        }

    @Test
    fun `given an import not completed when recent runs then the type is skipped`() =
        runTest {
            rig().use { rig ->
                val syncer = RecordingSyncer(HealthDataType.STEPS, emptySet())

                recentPasses(rig, listOf(syncer)).recent()

                assertEquals(0, syncer.windows.size)
            }
        }

    @Test
    fun `given no history access when recent runs then the start is not older than thirty days`() =
        runTest {
            rig().use { rig ->
                historyGranted = false
                markImported(rig, HealthDataType.STEPS)
                val syncer = RecordingSyncer(HealthDataType.STEPS, emptySet())

                recentPasses(rig, listOf(syncer)).recent()

                val window = syncer.windows.single()
                // The clip is never older than the 30 days Health Connect exposes.
                assertTrue(
                    window.start >=
                        TestDates.TODAY
                            .atStartOfDay(zone)
                            .toInstant()
                            .minus(java.time.Duration.ofDays(30)),
                )
            }
        }

    private fun aStepsRecordToday(): com.ruizurraca.healthmanager.core.healthconnect.dto.HcStepsRecord =
        com.ruizurraca.healthmanager.core.healthconnect.dto.HcStepsRecord(
            id = "steps-today",
            lastModified = TestDates.NOW,
            originPackage = "com.test.watch",
            start = TestDates.atDay(15, hour = 9),
            startOffsetSeconds = 0,
            end = TestDates.atDay(15, hour = 10),
            endOffsetSeconds = 0,
            count = 1200,
        )

    /** A syncer that records the window it was given; the engine's gating and isolation stay real. */
    private class RecordingSyncer(
        override val type: HealthDataType,
        override val requiredPermissions: Set<String>,
        private val failWith: Exception? = null,
    ) : TypeSyncer {
        val windows = mutableListOf<TimeWindow>()

        override suspend fun sync(trigger: String): TypeSyncResult =
            TypeSyncResult.Synced(upserted = 0, deleted = 0, daysRecomputed = 0)

        override suspend fun readWindow(window: TimeWindow) {
            windows += window
            failWith?.let { throw it }
        }
    }
}
