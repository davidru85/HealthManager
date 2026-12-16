package com.ruizurraca.healthmanager.core.data.sync

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.data.sync.steps.StepsSyncer
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncFailure
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The defect this closes: an expired changes token was a typed exception that **nothing caught**.
 * It escaped the syncer, `sync_state` kept the old token, and every later run threw again — the type
 * was dead until the app was reinstalled.
 *
 * The syncer must instead re-read a window and reconcile orphans, then store a fresh token and
 * report success. A recoverable condition that is recorded as a permanent failure is the same defect
 * wearing a different hat.
 */
@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
class TokenExpiredSyncerRecoveryTest {
    private val now = Instant.parse("2026-12-16T12:00:00Z")

    private fun db(): HealthDatabase =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    private fun access(database: HealthDatabase) =
        object : DatabaseAccess {
            override suspend fun <T> read(block: suspend (HealthDatabase) -> T): T = block(database)

            override suspend fun <T> write(block: suspend (HealthDatabase) -> T): T = block(database)

            override fun <T> observe(query: (HealthDatabase) -> Flow<T>): Flow<T> = query(database)
        }

    /** Expired on the changes call, fine on the re-read. */
    private class ExpiredOnceSource(
        private val onReRead: () -> Unit,
    ) : HealthConnectDataSource by FailingSource() {
        var reReads = 0
        var newTokens = 0

        override suspend fun availability() = com.ruizurraca.healthmanager.core.healthconnect.HcAvailability.AVAILABLE

        override suspend fun grantedPermissions(): Set<String> = setOf("android.permission.health.READ_STEPS")

        override suspend fun changesToken(
            type: HealthDataType,
            recordClasses: Set<HcRecordClass>,
        ): String {
            newTokens++
            return "fresh"
        }

        override suspend fun changes(
            type: HealthDataType,
            token: String,
        ): com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage =
            // On the first run the stored token is "expired": the page says so.
            com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage(
                upserts = emptyList(),
                deletedIds = emptyList(),
                nextToken = token,
                hasMore = false,
                tokenExpired = token == "expired",
            )

        override suspend fun read(
            type: HealthDataType,
            window: com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow,
            pageToken: String?,
            classes: Set<HcRecordClass>,
        ): HcRecordsPage {
            reReads++
            onReRead()
            return HcRecordsPage(records = emptyList(), nextPageToken = null)
        }
    }

    private fun syncer(
        store: SyncStateStore,
        source: HealthConnectDataSource,
        database: HealthDatabase,
    ) = StepsSyncer(
        dataSource = source,
        store = store,
        // The real applier: it is what persists the token, so a stub here would hide exactly the
        // behaviour under test.
        applyPage = { page, cursor ->
            com.ruizurraca.healthmanager.core.database
                .StepsChangeApplier(
                    transactionRunner =
                        com.ruizurraca.healthmanager.core.database
                            .RoomTransactionRunner(database),
                    stepsDao = database.stepsDao(),
                    dirtyDayDao = database.dirtyDayDao(),
                    syncStateDao = database.syncStateDao(),
                    nowEpochMs = { now.toEpochMilli() },
                ).apply(page, cursor = cursor)
        },
        drainDays = { 0 },
        mapper = SyncExceptionMapper { },
        clock = Clock.fixed(now, ZoneOffset.UTC),
    )

    @Test
    fun `given an expired token then the syncer re-reads instead of failing forever`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            // A completed initial import, so the next run is incremental and uses the stored token.
            database.syncStateDao().upsert(
                com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity(
                    dataType = HealthDataType.STEPS,
                    changesToken = "expired",
                    tokenObtainedAtEpochMs = 0,
                    lastSuccessAtEpochMs = now.minusSeconds(86_400).toEpochMilli(),
                    initialSyncCompletedAtEpochMs = now.minusSeconds(86_400).toEpochMilli(),
                    importCursorEpochMs = null,
                    importWindowStartEpochMs = null,
                    importWindowEndEpochMs = null,
                    importTotalBlocks = null,
                    importCompletedBlocks = null,
                    permissionMissing = false,
                    tokenRecordClasses = null,
                    lastError = null,
                    consecutiveFailures = 0,
                ),
            )
            val source = ExpiredOnceSource(onReRead = { })

            val result = syncer(store, source, database).sync("manual")

            // It recovered: the re-read happened, a fresh token was requested and success was recorded.
            assertEquals(1, source.reReads)
            assertEquals(1, source.newTokens)
            val state = store.get(HealthDataType.STEPS)
            assertEquals("fresh", state?.changesToken)
            assertFalse(state?.permissionMissing ?: true)
            assertTrue(result is com.ruizurraca.healthmanager.core.model.TypeSyncResult.Synced)
            database.close()
        }

    @Test
    fun `given an expired token then no failure is counted`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            database.syncStateDao().upsert(
                com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity(
                    dataType = HealthDataType.STEPS,
                    changesToken = "expired",
                    tokenObtainedAtEpochMs = 0,
                    lastSuccessAtEpochMs = now.minusSeconds(86_400).toEpochMilli(),
                    initialSyncCompletedAtEpochMs = now.minusSeconds(86_400).toEpochMilli(),
                    importCursorEpochMs = null,
                    importWindowStartEpochMs = null,
                    importWindowEndEpochMs = null,
                    importTotalBlocks = null,
                    importCompletedBlocks = null,
                    permissionMissing = false,
                    tokenRecordClasses = null,
                    lastError = null,
                    consecutiveFailures = 0,
                ),
            )

            syncer(store, ExpiredOnceSource(onReRead = {}), database).sync("manual")

            // A recoverable condition must not look like a broken type in the settings screen.
            assertEquals(0, store.get(HealthDataType.STEPS)?.consecutiveFailures)
            assertEquals(null, store.get(HealthDataType.STEPS)?.lastError)
            assertTrue(store.get(HealthDataType.STEPS)?.lastSuccessAtEpochMs != null)
            database.close()
        }
}
