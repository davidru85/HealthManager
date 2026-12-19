package com.ruizurraca.healthmanager.core.data.sync

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.data.sync.calories.CaloriesSyncer
import com.ruizurraca.healthmanager.core.data.sync.exercise.ExerciseSyncer
import com.ruizurraca.healthmanager.core.data.sync.sleep.SleepSyncer
import com.ruizurraca.healthmanager.core.data.sync.weight.WeightSyncer
import com.ruizurraca.healthmanager.core.database.CaloriesChangeApplier
import com.ruizurraca.healthmanager.core.database.ExerciseChangeApplier
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.RoomTransactionRunner
import com.ruizurraca.healthmanager.core.database.SleepChangeApplier
import com.ruizurraca.healthmanager.core.database.WeightChangeApplier
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.entity.CaloriesRecordEntity
import com.ruizurraca.healthmanager.core.database.entity.ExerciseSessionEntity
import com.ruizurraca.healthmanager.core.database.entity.SleepSessionEntity
import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.database.entity.WeightRecordEntity
import com.ruizurraca.healthmanager.core.healthconnect.HcAvailability
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.CaloriesKind
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcCaloriesRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcExerciseRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcSleepRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcWeightRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypeSyncResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The four non-steps types treated an expired token as a fatal error: it escaped the syncer and
 * aborted the whole run, and the type never recovered. Each one now re-reads a window, deletes the
 * rows that disappeared from it, keeps the ones that did not, and stores a fresh token.
 *
 * Assertions are on Room's final state, not on internal calls.
 */
@RunWith(RobolectricTestRunner::class)
class TokenExpiredAllTypesTest {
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

    private fun completedState(type: HealthDataType) =
        SyncStateEntity(
            dataType = type,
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
        )

    /** Expired on the changes call; the re-read returns exactly what the test lists. */
    private class ExpiredSource(
        private val records: List<HcRecord>,
        private val classes: Set<HcRecordClass>,
    ) : HealthConnectDataSource by FailingSource() {
        var newTokens = 0
        var reReads = 0

        override suspend fun availability() = HcAvailability.AVAILABLE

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
        ): HcChangesPage =
            HcChangesPage(
                upserts = emptyList(),
                deletedIds = emptyList(),
                nextToken = token,
                hasMore = false,
                tokenExpired = token == "expired",
            )

        override suspend fun read(
            type: HealthDataType,
            window: TimeWindow,
            pageToken: String?,
            recordClasses: Set<HcRecordClass>,
        ): HcRecordsPage {
            reReads++
            return HcRecordsPage(records = records.filter { it.recordClass in this.classes }, nextPageToken = null)
        }
    }

    private fun at(
        day: Int,
        hour: Int,
    ): Instant = LocalDate.of(2026, 12, day).atTime(hour, 0).toInstant(ZoneOffset.UTC)

    private fun weight(
        id: String,
        day: Int,
    ) = HcWeightRecord(
        id = id,
        lastModified = now.minusSeconds(60),
        originPackage = "com.scale",
        time = at(day, 8),
        offsetSeconds = 0,
        kg = 70.0,
    )

    private fun exercise(
        id: String,
        day: Int,
    ) = HcExerciseRecord(
        id = id,
        lastModified = now.minusSeconds(60),
        originPackage = "com.watch",
        start = at(day, 18),
        startOffsetSeconds = 0,
        end = at(day, 19),
        endOffsetSeconds = 0,
        exerciseTypeCode = 8,
        title = null,
        notes = null,
    )

    private fun sleep(
        id: String,
        day: Int,
    ) = HcSleepRecord(
        id = id,
        lastModified = now.minusSeconds(60),
        originPackage = "com.watch",
        start = at(day, 23),
        startOffsetSeconds = 0,
        end = at(day + 1, 7),
        endOffsetSeconds = 0,
        title = null,
        stages = emptyList(),
    )

    private fun calories(
        id: String,
        day: Int,
    ) = HcCaloriesRecord(
        id = id,
        lastModified = now.minusSeconds(60),
        originPackage = "com.watch",
        start = at(day, 0),
        startOffsetSeconds = 0,
        end = at(day, 23),
        endOffsetSeconds = 0,
        kcal = 2000.0,
        kind = CaloriesKind.TOTAL,
    )

    private fun exerciseRow(
        id: String,
        day: Int,
    ) = ExerciseSessionEntity(
        hcId = id,
        exerciseType = 8,
        title = null,
        notes = null,
        startEpochMs = at(day, 18).toEpochMilli(),
        startOffsetSeconds = 0,
        endEpochMs = at(day, 19).toEpochMilli(),
        endOffsetSeconds = 0,
        originPackage = "com.watch",
        lastModifiedEpochMs = 1,
        localDateStart = LocalDate.of(2026, 12, day),
        localDateEnd = LocalDate.of(2026, 12, day),
        duplicateOf = null,
    )

    private fun sleepRow(
        id: String,
        day: Int,
    ) = SleepSessionEntity(
        hcId = id,
        startEpochMs = at(day, 23).toEpochMilli(),
        startOffsetSeconds = 0,
        endEpochMs = at(day + 1, 7).toEpochMilli(),
        endOffsetSeconds = 0,
        title = null,
        originPackage = "com.watch",
        lastModifiedEpochMs = 1,
        wakeDate = LocalDate.of(2026, 12, day + 1),
        duplicateOf = null,
    )

    private fun caloriesRow(
        id: String,
        date: LocalDate,
    ) = CaloriesRecordEntity(
        hcId = id,
        startEpochMs = date.atTime(0, 0).toInstant(ZoneOffset.UTC).toEpochMilli(),
        startOffsetSeconds = 0,
        endEpochMs = date.atTime(23, 0).toInstant(ZoneOffset.UTC).toEpochMilli(),
        endOffsetSeconds = 0,
        kcal = 100.0,
        kind = "TOTAL",
        originPackage = "com.watch",
        lastModifiedEpochMs = 1,
        localDateStart = date,
        localDateEnd = date,
    )

    private fun storedWeight(
        id: String,
        day: Int,
    ) = WeightRecordEntity(
        hcId = id,
        timeEpochMs = at(day, 8).toEpochMilli(),
        zoneOffsetSeconds = 0,
        weightKg = 70.0,
        originPackage = "com.scale",
        lastModifiedEpochMs = 1,
        localDate = LocalDate.of(2026, 12, day),
        duplicateOf = null,
    )

    private fun weightApplier(database: HealthDatabase) =
        WeightChangeApplier(
            RoomTransactionRunner(database),
            database.weightDao(),
            database.dirtyDayDao(),
            database.syncStateDao(),
            nowEpochMs = { now.toEpochMilli() },
        )

    @Test
    fun `given an expired weight token then a fresh token is stored and orphans are deleted`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            database.syncStateDao().upsert(completedState(HealthDataType.WEIGHT))
            // One row still present in the re-read, one that disappeared.
            database.weightDao().upsertRecords(listOf(storedWeight("kept", 15), storedWeight("gone", 10)))
            val source = ExpiredSource(records = listOf(weight("kept", 15)), classes = setOf(HcRecordClass.WEIGHT))

            val result =
                WeightSyncer(
                    dataSource = source,
                    store = store,
                    applyPage = { page, cursor -> weightApplier(database).apply(page, cursor = cursor) },
                    resolveDuplicates = { },
                    mapper = SyncExceptionMapper { },
                    clock = clock,
                    historyGranted = { true },
                    historyRange = { Duration.ofDays(30) },
                ).sync("manual")

            assertTrue(result is TypeSyncResult.Synced)
            assertEquals("fresh", store.get(HealthDataType.WEIGHT)?.changesToken)
            assertEquals(1, source.reReads)
            assertEquals(
                listOf("kept"),
                database
                    .weightDao()
                    .recordsBetween(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31))
                    .map { it.hcId },
            )
            database.close()
        }

    @Test
    fun `given an expired exercise token then a fresh token is stored and orphans are deleted`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            database.syncStateDao().upsert(completedState(HealthDataType.EXERCISE))
            database.exerciseDao().upsertSessions(listOf(exerciseRow("kept", 15), exerciseRow("gone", 10)))
            val source = ExpiredSource(records = listOf(exercise("kept", 15)), classes = setOf(HcRecordClass.EXERCISE))

            val result =
                ExerciseSyncer(
                    dataSource = source,
                    store = store,
                    applyPage = { page, cursor ->
                        ExerciseChangeApplier(
                            RoomTransactionRunner(database),
                            database.exerciseDao(),
                            database.dirtyDayDao(),
                            database.syncStateDao(),
                            nowEpochMs = { now.toEpochMilli() },
                        ).apply(page, cursor = cursor)
                    },
                    resolveDuplicates = { },
                    mapper = SyncExceptionMapper { },
                    clock = clock,
                    historyGranted = { true },
                    historyRange = { Duration.ofDays(30) },
                ).sync("manual")

            assertTrue(result is TypeSyncResult.Synced)
            assertEquals("fresh", store.get(HealthDataType.EXERCISE)?.changesToken)
            // The orphan from the 10th is gone; only the row the re-read returned remains.
            val remaining = database.exerciseDao().candidatesForDates(listOf(LocalDate.of(2026, 12, 15)))
            assertEquals(listOf("kept"), remaining.map { it.hcId })
            assertEquals(1, database.exerciseDao().countRecords())
            database.close()
        }

    @Test
    fun `given an expired sleep token then a fresh token is stored and orphans are deleted`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            database.syncStateDao().upsert(completedState(HealthDataType.SLEEP))
            database.sleepDao().upsertSessions(listOf(sleepRow("kept", 15), sleepRow("gone", 10)))
            val source = ExpiredSource(records = listOf(sleep("kept", 15)), classes = setOf(HcRecordClass.SLEEP))

            val result =
                SleepSyncer(
                    dataSource = source,
                    store = store,
                    applyPage = { page, cursor ->
                        SleepChangeApplier(
                            RoomTransactionRunner(database),
                            database.sleepDao(),
                            database.dirtyDayDao(),
                            database.syncStateDao(),
                            nowEpochMs = { now.toEpochMilli() },
                        ).apply(page, cursor = cursor)
                    },
                    resolveDuplicates = { },
                    mapper = SyncExceptionMapper { },
                    clock = clock,
                    historyGranted = { true },
                    historyRange = { Duration.ofDays(30) },
                ).sync("manual")

            assertTrue(result is TypeSyncResult.Synced)
            assertEquals("fresh", store.get(HealthDataType.SLEEP)?.changesToken)
            assertEquals(1, database.sleepDao().countSessions())
            database.close()
        }

    @Test
    fun `given an expired calories token then rows outside the re-read survive`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            database.syncStateDao().upsert(completedState(HealthDataType.CALORIES))
            // One row inside the window and one far older: only the window may be reconciled.
            database.caloriesDao().upsertRecords(
                listOf(
                    caloriesRow("inside", LocalDate.of(2026, 12, 15)),
                    caloriesRow("old", LocalDate.of(2025, 1, 1)),
                ),
            )
            val source =
                ExpiredSource(records = listOf(calories("inside", 15)), classes = setOf(HcRecordClass.CALORIES_TOTAL))

            val result =
                CaloriesSyncer(
                    dataSource = source,
                    store = store,
                    applyPage = { page, cursor ->
                        CaloriesChangeApplier(
                            RoomTransactionRunner(database),
                            database.caloriesDao(),
                            database.dirtyDayDao(),
                            database.syncStateDao(),
                            nowEpochMs = { now.toEpochMilli() },
                        ).apply(page, cursor = cursor)
                    },
                    drainDays = { 0 },
                    mapper = SyncExceptionMapper { },
                    clock = clock,
                    historyGranted = { true },
                    historyRange = { Duration.ofDays(30) },
                    grantedPermissions = { setOf(CaloriesSyncer.PERMISSION_READ_TOTAL) },
                ).sync("manual")

            assertTrue(result is TypeSyncResult.Synced)
            assertEquals("fresh", store.get(HealthDataType.CALORIES)?.changesToken)
            assertEquals(2, database.caloriesDao().countRecords())
            database.close()
        }
}
