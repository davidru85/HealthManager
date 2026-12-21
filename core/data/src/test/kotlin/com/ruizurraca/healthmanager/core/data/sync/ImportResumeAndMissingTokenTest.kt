package com.ruizurraca.healthmanager.core.data.sync

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.data.sync.calories.CaloriesSyncer
import com.ruizurraca.healthmanager.core.data.sync.exercise.ExerciseSyncer
import com.ruizurraca.healthmanager.core.data.sync.sleep.SleepSyncer
import com.ruizurraca.healthmanager.core.data.sync.weight.WeightSyncer
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.healthconnect.HcAvailability
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypeSyncResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Two import defects in one place:
 *
 * - a resumed initial import requested a **new** token, so every change made between the two requests
 *   was never delivered (F-11);
 * - a type that had completed but stored no token read nothing forever and reported success (F-12).
 */
@RunWith(RobolectricTestRunner::class)
class ImportResumeAndMissingTokenTest {
    private val now = Instant.parse("2026-12-16T12:00:00Z")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)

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

    private class Source : HealthConnectDataSource by FailingSource() {
        var tokenRequests = 0
        var reads = 0

        override suspend fun availability() = HcAvailability.AVAILABLE

        override suspend fun grantedPermissions(): Set<String> = setOf("android.permission.health.READ_STEPS")

        override suspend fun changesToken(
            type: HealthDataType,
            recordClasses: Set<HcRecordClass>,
        ): String {
            tokenRequests++
            return "new-token"
        }

        override suspend fun read(
            type: HealthDataType,
            window: TimeWindow,
            pageToken: String?,
            recordClasses: Set<HcRecordClass>,
        ): HcRecordsPage {
            reads++
            return HcRecordsPage(emptyList(), null)
        }

        override suspend fun changes(
            type: HealthDataType,
            token: String,
        ): HcChangesPage = HcChangesPage(emptyList(), emptyList(), token, false, false)
    }

    private fun partialImport(
        type: HealthDataType,
        token: String?,
    ) = SyncStateEntity(
        dataType = type,
        changesToken = token,
        tokenObtainedAtEpochMs = token?.let { 1_000L },
        lastSuccessAtEpochMs = null,
        initialSyncCompletedAtEpochMs = null,
        importCursorEpochMs = null,
        importWindowStartEpochMs = now.minusSeconds(86_400 * 21).toEpochMilli(),
        importWindowEndEpochMs = now.toEpochMilli(),
        importTotalBlocks = 3,
        importCompletedBlocks = 1,
        permissionMissing = false,
        tokenRecordClasses = token?.let { if (type == HealthDataType.CALORIES) "CALORIES_TOTAL" else "WEIGHT" },
        lastError = null,
        consecutiveFailures = 0,
    )

    private fun completedWithoutToken(type: HealthDataType) =
        SyncStateEntity(
            dataType = type,
            changesToken = null,
            tokenObtainedAtEpochMs = null,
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
        )

    private fun weightSyncer(
        store: SyncStateStore,
        source: HealthConnectDataSource,
    ) = WeightSyncer(
        dataSource = source,
        store = store,
        applyPage = { _, _ -> applied() },
        resolveDuplicates = { },
        mapper = SyncExceptionMapper { },
        clock = clock,
    )

    private fun caloriesSyncer(
        store: SyncStateStore,
        source: HealthConnectDataSource,
    ) = CaloriesSyncer(
        dataSource = source,
        store = store,
        applyPage = { _, _ -> applied() },
        drainDays = { 0 },
        mapper = SyncExceptionMapper { },
        clock = clock,
    )

    private fun exerciseSyncer(
        store: SyncStateStore,
        source: HealthConnectDataSource,
    ) = ExerciseSyncer(
        dataSource = source,
        store = store,
        applyPage = { _, _ -> applied() },
        resolveDuplicates = { },
        mapper = SyncExceptionMapper { },
        clock = clock,
    )

    private fun sleepSyncer(
        store: SyncStateStore,
        source: HealthConnectDataSource,
    ) = SleepSyncer(
        dataSource = source,
        store = store,
        applyPage = { _, _ -> applied() },
        resolveDuplicates = { },
        mapper = SyncExceptionMapper { },
        clock = clock,
    )

    @Test
    fun `given an interrupted weight import then the stored token is kept, not a new one`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            database.syncStateDao().upsert(partialImport(HealthDataType.WEIGHT, token = "first-token"))
            val source = Source()

            weightSyncer(store, source).sync("manual")

            // A new token would drop every change between the two token requests.
            assertEquals(0, source.tokenRequests)
            assertTrue(source.reads > 0)
            assertEquals("first-token", store.get(HealthDataType.WEIGHT)?.changesToken)
            database.close()
        }

    @Test
    fun `given an interrupted calories import then the stored token is kept`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            database.syncStateDao().upsert(partialImport(HealthDataType.CALORIES, token = "first-token"))
            val source = Source()

            caloriesSyncer(store, source).sync("manual")

            assertEquals(0, source.tokenRequests)
            assertEquals("first-token", store.get(HealthDataType.CALORIES)?.changesToken)
            database.close()
        }

    @Test
    fun `given an interrupted exercise import then the stored token is kept`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            database.syncStateDao().upsert(partialImport(HealthDataType.EXERCISE, token = "first-token"))
            val source = Source()

            exerciseSyncer(store, source).sync("manual")

            assertEquals(0, source.tokenRequests)
            assertEquals("first-token", store.get(HealthDataType.EXERCISE)?.changesToken)
            database.close()
        }

    @Test
    fun `given an interrupted sleep import then the stored token is kept`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            database.syncStateDao().upsert(partialImport(HealthDataType.SLEEP, token = "first-token"))
            val source = Source()

            sleepSyncer(store, source).sync("manual")

            assertEquals(0, source.tokenRequests)
            assertEquals("first-token", store.get(HealthDataType.SLEEP)?.changesToken)
            database.close()
        }

    @Test
    fun `given a completed weight type with no token then the import restarts instead of reading nothing`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            database.syncStateDao().upsert(completedWithoutToken(HealthDataType.WEIGHT))
            val source = Source()

            val result = weightSyncer(store, source).sync("manual")

            // Before the fix it returned an empty Counts() and marked success: nothing was ever read.
            assertTrue(result is TypeSyncResult.Synced)
            assertEquals(1, source.tokenRequests)
            assertTrue(source.reads > 0)
            assertNotNull(store.get(HealthDataType.WEIGHT)?.initialSyncCompletedAtEpochMs)
            database.close()
        }

    @Test
    fun `given a completed calories type with no token then the import restarts`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            database.syncStateDao().upsert(completedWithoutToken(HealthDataType.CALORIES))
            val source = Source()

            caloriesSyncer(store, source).sync("manual")

            assertEquals(1, source.tokenRequests)
            assertTrue(source.reads > 0)
            database.close()
        }

    @Test
    fun `given a completed exercise type with no token then the import restarts`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            database.syncStateDao().upsert(completedWithoutToken(HealthDataType.EXERCISE))
            val source = Source()

            exerciseSyncer(store, source).sync("manual")

            assertEquals(1, source.tokenRequests)
            assertTrue(source.reads > 0)
            database.close()
        }

    @Test
    fun `given a completed sleep type with no token then the import restarts`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            database.syncStateDao().upsert(completedWithoutToken(HealthDataType.SLEEP))
            val source = Source()

            sleepSyncer(store, source).sync("manual")

            assertEquals(1, source.tokenRequests)
            assertTrue(source.reads > 0)
            database.close()
        }
}
