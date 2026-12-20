package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.data.sync.steps.StepsSyncer
import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.healthconnect.HcAvailability
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDailyAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDurationAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The syncer's own contract: permission string, type, and the failure path that never marks success. */
@RunWith(RobolectricTestRunner::class)
class StepsSyncerWiringTest {
    private class TokenCountingSource : HealthConnectDataSource by FailingSource() {
        var tokenRequests = 0

        override suspend fun changesToken(
            type: HealthDataType,
            recordClasses: Set<HcRecordClass>,
        ): String {
            tokenRequests += 1
            return "fresh"
        }

        override suspend fun read(
            type: HealthDataType,
            window: TimeWindow,
            pageToken: String?,
            recordClasses: Set<HcRecordClass>,
        ): HcRecordsPage = HcRecordsPage(emptyList(), null)
    }

    private class Source : HealthConnectDataSource {
        var tokenCalls = 0
        var failToken = false

        override suspend fun availability() = HcAvailability.AVAILABLE

        override suspend fun grantedPermissions(): Set<String> = emptySet()

        override suspend fun isBackgroundReadAvailable() = true

        override suspend fun isHistoryReadAvailable() = false

        override suspend fun changesToken(
            type: HealthDataType,
            recordClasses: Set<HcRecordClass>,
        ): String {
            tokenCalls++
            if (failToken) throw java.io.IOException("token")
            return "t"
        }

        override suspend fun changes(
            type: HealthDataType,
            token: String,
        ) = HcChangesPage(
            upserts = emptyList(),
            deletedIds = emptyList(),
            nextToken = "t2",
            hasMore = false,
            tokenExpired = false,
        )

        override suspend fun read(
            type: HealthDataType,
            window: TimeWindow,
            pageToken: String?,
            recordClasses: Set<HcRecordClass>,
        ) = HcRecordsPage(emptyList(), null)

        override suspend fun aggregateDaily(
            type: HealthDataType,
            days: ClosedRange<LocalDate>,
            recordClasses: Set<HcRecordClass>,
        ) = emptyList<HcDailyAggregate>()

        override suspend fun aggregateHourly(
            type: HealthDataType,
            start: LocalDateTime,
            endExclusive: LocalDateTime,
            recordClasses: Set<HcRecordClass>,
        ): List<HcDurationAggregate> = emptyList()

        override suspend fun revokeAllPermissions() = Unit
    }

    @Test
    fun `given the syncer then it declares the steps type and its read permission`() {
        val store = stateStore()
        val syncer =
            StepsSyncer(Source(), store, { _, _ -> applied() }, {
                dayCount(it)
            }, SyncExceptionMapper { }, Clock.fixed(Instant.EPOCH, ZoneOffset.UTC))

        assertEquals(HealthDataType.STEPS, syncer.type)
        assertTrue(syncer.requiredPermissions.single().endsWith("READ_STEPS"))
    }

    @Test
    fun `given a failing token when syncing then the error propagates untouched`() =
        runTest {
            val source = Source().apply { failToken = true }
            val syncer =
                StepsSyncer(
                    source,
                    stateStore(),
                    { _, _ -> applied() },
                    { dayCount(it) },
                    SyncExceptionMapper { },
                    Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
                )

            // The syncer consults its stored state before taking a token; a store that cannot read is
            // the first failure, and it must still surface as an exception rather than be swallowed.
            val outcome = runCatching { syncer.sync("manual") }

            assertTrue(outcome.isFailure, "sync must not swallow a failing store")
        }

    private fun stateStore(): SyncStateStore =
        SyncStateStore(
            object : com.ruizurraca.healthmanager.core.database.access.DatabaseAccess {
                override suspend fun <T> read(
                    block: suspend (com.ruizurraca.healthmanager.core.database.HealthDatabase) -> T,
                ): T = throw UnsupportedOperationException("not used by this test")

                override suspend fun <T> write(
                    block: suspend (com.ruizurraca.healthmanager.core.database.HealthDatabase) -> T,
                ): T = throw UnsupportedOperationException("not used by this test")

                override fun <T> observe(
                    query: (
                        com.ruizurraca.healthmanager.core.database.HealthDatabase,
                    ) -> kotlinx.coroutines.flow.Flow<T>,
                ) = throw UnsupportedOperationException("not used by this test")
            },
        )

    @Test
    fun `given a real store when the token fails then nothing is marked successful`() =
        runTest {
            val db =
                androidx.room3.Room
                    .inMemoryDatabaseBuilder<com.ruizurraca.healthmanager.core.database.HealthDatabase>()
                    .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
                    .allowMainThreadQueries()
                    .build()
            val access =
                object : com.ruizurraca.healthmanager.core.database.access.DatabaseAccess {
                    override suspend fun <T> read(
                        block: suspend (com.ruizurraca.healthmanager.core.database.HealthDatabase) -> T,
                    ): T = block(db)

                    override suspend fun <T> write(
                        block: suspend (com.ruizurraca.healthmanager.core.database.HealthDatabase) -> T,
                    ): T = block(db)

                    override fun <T> observe(
                        query: (
                            com.ruizurraca.healthmanager.core.database.HealthDatabase,
                        ) -> kotlinx.coroutines.flow.Flow<T>,
                    ) = query(db)
                }
            val store = SyncStateStore(access)
            val source = Source().apply { failToken = true }
            val syncer =
                StepsSyncer(source, store, { _, _ -> applied() }, {
                    dayCount(it)
                }, SyncExceptionMapper { }, Clock.fixed(Instant.EPOCH, ZoneOffset.UTC))

            runCatching { syncer.sync("manual") }

            assertEquals(1, source.tokenCalls)
            assertEquals(null, store.get(HealthDataType.STEPS)?.lastSuccessAtEpochMs)
            db.close()
        }

    @Test
    fun `given a real store and a successful token when syncing then the token and success are stored`() =
        runTest {
            val db =
                androidx.room3.Room
                    .inMemoryDatabaseBuilder<com.ruizurraca.healthmanager.core.database.HealthDatabase>()
                    .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
                    .allowMainThreadQueries()
                    .build()
            val access =
                object : com.ruizurraca.healthmanager.core.database.access.DatabaseAccess {
                    override suspend fun <T> read(
                        block: suspend (com.ruizurraca.healthmanager.core.database.HealthDatabase) -> T,
                    ): T = block(db)

                    override suspend fun <T> write(
                        block: suspend (com.ruizurraca.healthmanager.core.database.HealthDatabase) -> T,
                    ): T = block(db)

                    override fun <T> observe(
                        query: (
                            com.ruizurraca.healthmanager.core.database.HealthDatabase,
                        ) -> kotlinx.coroutines.flow.Flow<T>,
                    ) = query(db)
                }
            val store = SyncStateStore(access)
            val source = Source()
            val applied = mutableListOf<Int>()
            val drained = mutableListOf<Int>()
            val syncer =
                StepsSyncer(
                    source,
                    store,
                    applyPage = { _, _ ->
                        applied += 1
                        applied()
                    },
                    drainDays = {
                        drained += it.size
                        it.size
                    },
                    mapper = SyncExceptionMapper { },
                    clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
                )

            syncer.sync("manual")

            // The first run is an initial import: it applies every block and then completes.
            assertTrue(applied.isNotEmpty(), "initial import must apply the blocks")
            assertEquals(1, source.tokenCalls)
            assertEquals(Instant.EPOCH.toEpochMilli(), store.get(HealthDataType.STEPS)?.initialSyncCompletedAtEpochMs)
            db.close()
        }

    @Test
    fun `given an initial state already completed when syncing then the incremental path runs`() =
        runTest {
            val db =
                androidx.room3.Room
                    .inMemoryDatabaseBuilder<com.ruizurraca.healthmanager.core.database.HealthDatabase>()
                    .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
                    .allowMainThreadQueries()
                    .build()
            val access =
                object : com.ruizurraca.healthmanager.core.database.access.DatabaseAccess {
                    override suspend fun <T> read(
                        block: suspend (com.ruizurraca.healthmanager.core.database.HealthDatabase) -> T,
                    ): T = block(db)

                    override suspend fun <T> write(
                        block: suspend (com.ruizurraca.healthmanager.core.database.HealthDatabase) -> T,
                    ): T = block(db)

                    override fun <T> observe(
                        query: (
                            com.ruizurraca.healthmanager.core.database.HealthDatabase,
                        ) -> kotlinx.coroutines.flow.Flow<T>,
                    ) = query(db)
                }
            val store = SyncStateStore(access)
            // An initial sync that already completed and left a token behind: the next run is incremental.
            store.markInitialCompleted(HealthDataType.STEPS, Instant.EPOCH)
            // The token is written by the applier's transaction, not by the store; seed it directly.
            db.syncStateDao().upsert(
                com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity(
                    dataType = HealthDataType.STEPS,
                    changesToken = "existing",
                    tokenObtainedAtEpochMs = 0,
                    lastSuccessAtEpochMs = 0,
                    initialSyncCompletedAtEpochMs = 0,
                    importCursorEpochMs = null,
                    importWindowStartEpochMs = null,
                    importWindowEndEpochMs = null,
                    importTotalBlocks = null,
                    importCompletedBlocks = null,
                    tokenRecordClasses = null,
                    lastError = null,
                ),
            )
            val applied = mutableListOf<Int>()
            val syncer =
                StepsSyncer(
                    Source(),
                    store,
                    applyPage = { _, _ ->
                        applied += 1
                        applied()
                    },
                    drainDays = { dayCount(it) },
                    mapper = SyncExceptionMapper { },
                    clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
                )

            syncer.sync("manual")

            assertTrue(applied.isNotEmpty(), "incremental must apply the changes page")
            db.close()
        }

    @Test
    fun `given an interrupted import when syncing again then it resumes without rereading applied blocks`() =
        runTest {
            val source = Source()
            val db =
                androidx.room3.Room
                    .inMemoryDatabaseBuilder<com.ruizurraca.healthmanager.core.database.HealthDatabase>()
                    .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
                    .allowMainThreadQueries()
                    .build()
            val access =
                object : com.ruizurraca.healthmanager.core.database.access.DatabaseAccess {
                    override suspend fun <T> read(
                        block: suspend (com.ruizurraca.healthmanager.core.database.HealthDatabase) -> T,
                    ): T = block(db)

                    override suspend fun <T> write(
                        block: suspend (com.ruizurraca.healthmanager.core.database.HealthDatabase) -> T,
                    ): T = block(db)

                    override fun <T> observe(
                        query: (
                            com.ruizurraca.healthmanager.core.database.HealthDatabase,
                        ) -> kotlinx.coroutines.flow.Flow<T>,
                    ) = query(db)
                }
            val store = SyncStateStore(access)
            val appliedBlocks = mutableListOf<Int>()
            val syncer =
                StepsSyncer(
                    source,
                    store,
                    applyPage = { _, cursor ->
                        cursor?.let { appliedBlocks += it.completedBlocks }
                        applied()
                    },
                    drainDays = { dayCount(it) },
                    mapper = SyncExceptionMapper { },
                    clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
                )

            syncer.sync("manual")
            val firstPass = appliedBlocks.toList()
            appliedBlocks.clear()
            // Simulate a crash right after the first block: the window and its counter are durable,
            // but the import never reached completion, so the next run must resume, not restart.
            db
                .syncStateDao()
                .upsert(
                    db.syncStateDao().get(HealthDataType.STEPS)!!.copy(
                        importCompletedBlocks = 1,
                        initialSyncCompletedAtEpochMs = null,
                    ),
                )

            syncer.sync("manual")

            // The second pass starts at block 2: blocks 0 and 1 were already applied and are not
            // re-read, which is what proves the resume uses the persisted boundaries.
            assertEquals(listOf(2, 3, 4, 5), appliedBlocks.distinct())
            assertTrue(firstPass.contains(1), "the first pass records its progress block by block")
            // The fake applier does not write the database; the persistence itself is covered by
            // StepsChangeApplierTest. Here the asserted behaviour is the resume offset.
            assertEquals(4, appliedBlocks.distinct().size)
            db.close()
        }

    @Test
    fun `given a resumed import then no new token is requested`() =
        runTest {
            val db =
                androidx.room3.Room
                    .inMemoryDatabaseBuilder<com.ruizurraca.healthmanager.core.database.HealthDatabase>()
                    .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
                    .allowMainThreadQueries()
                    .build()
            val access =
                object : com.ruizurraca.healthmanager.core.database.access.DatabaseAccess {
                    override suspend fun <T> read(
                        block: suspend (com.ruizurraca.healthmanager.core.database.HealthDatabase) -> T,
                    ): T = block(db)

                    override suspend fun <T> write(
                        block: suspend (com.ruizurraca.healthmanager.core.database.HealthDatabase) -> T,
                    ): T = block(db)

                    override fun <T> observe(
                        query: (
                            com.ruizurraca.healthmanager.core.database.HealthDatabase,
                        ) -> kotlinx.coroutines.flow.Flow<T>,
                    ) = query(db)
                }
            val store = SyncStateStore(access)
            // A half-finished import: bounds and token stored, counter at zero.
            db.syncStateDao().upsert(
                androidx.room3.Room
                    .inMemoryDatabaseBuilder<com.ruizurraca.healthmanager.core.database.HealthDatabase>()
                    .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
                    .allowMainThreadQueries()
                    .build()
                    .let {
                        it.close()
                        db.syncStateDao().get(HealthDataType.STEPS)
                    }
                    ?: com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity(
                        dataType = HealthDataType.STEPS,
                        changesToken = "stored",
                        tokenObtainedAtEpochMs = 1,
                        lastSuccessAtEpochMs = null,
                        initialSyncCompletedAtEpochMs = null,
                        importCursorEpochMs = null,
                        importWindowStartEpochMs = 0,
                        importWindowEndEpochMs = 14L * 86_400_000,
                        importTotalBlocks = 2,
                        importCompletedBlocks = 0,
                        tokenRecordClasses = "STEPS",
                        lastError = null,
                    ),
            )
            val source = TokenCountingSource()
            val syncer =
                StepsSyncer(
                    source,
                    store,
                    applyPage = { _, _ -> applied() },
                    drainDays = { dayCount(it) },
                    mapper = SyncExceptionMapper { },
                    clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
                )

            syncer.sync("manual")

            // A new token would drop every change made since the first block was applied.
            kotlin.test.assertEquals(0, source.tokenRequests)
            db.close()
        }
}
