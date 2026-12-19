package com.ruizurraca.healthmanager.core.data.sync

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.data.sync.calories.CaloriesSyncer
import com.ruizurraca.healthmanager.core.database.CaloriesChangeApplier
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.RoomTransactionRunner
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.healthconnect.HcAvailability
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.CaloriesKind
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcCaloriesRecord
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
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A token covers only the record classes it was issued for. Granting active calories after a token
 * for total alone was issued therefore never delivered the new class: `changes()` threw forever when
 * the class was revoked, and the grant was ignored. The signature mismatch now forces a resync.
 */
@RunWith(RobolectricTestRunner::class)
class CaloriesClassChangeTest {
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

    private class Source(
        private val records: List<HcCaloriesRecord>,
    ) : HealthConnectDataSource by FailingSource() {
        var tokenRequests = 0
        var reads = 0
        val changeClasses = mutableListOf<Set<HcRecordClass>>()

        override suspend fun availability() = HcAvailability.AVAILABLE

        override suspend fun grantedPermissions(): Set<String> =
            setOf(
                CaloriesSyncer.PERMISSION_READ_TOTAL,
                CaloriesSyncer.PERMISSION_READ_ACTIVE,
            )

        override suspend fun changesToken(
            type: HealthDataType,
            recordClasses: Set<HcRecordClass>,
        ): String {
            tokenRequests++
            return "fresh"
        }

        override suspend fun read(
            type: HealthDataType,
            window: TimeWindow,
            pageToken: String?,
            recordClasses: Set<HcRecordClass>,
        ): HcRecordsPage {
            reads++
            return HcRecordsPage(records = records.filter { it.recordClass in recordClasses }, nextPageToken = null)
        }

        override suspend fun changes(
            type: HealthDataType,
            token: String,
        ): HcChangesPage {
            changeClasses += setOf(HcRecordClass.CALORIES_TOTAL)
            return HcChangesPage(emptyList(), emptyList(), token, false, false)
        }
    }

    private fun calories(
        id: String,
        kind: CaloriesKind,
    ) = HcCaloriesRecord(
        id = id,
        lastModified = now.minusSeconds(60),
        originPackage = "com.watch",
        start = LocalDate.of(2026, 12, 15).atTime(0, 0).toInstant(ZoneOffset.UTC),
        startOffsetSeconds = 0,
        end = LocalDate.of(2026, 12, 15).atTime(23, 59).toInstant(ZoneOffset.UTC),
        endOffsetSeconds = 0,
        kcal = 100.0,
        kind = kind,
    )

    private suspend fun synced(
        database: HealthDatabase,
        source: Source,
    ) = CaloriesSyncer(
        dataSource = source,
        store = SyncStateStore(access(database)),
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
        historyRange = { java.time.Duration.ofDays(30) },
        grantedPermissions = {
            setOf(CaloriesSyncer.PERMISSION_READ_TOTAL, CaloriesSyncer.PERMISSION_READ_ACTIVE)
        },
    ).sync("manual")

    @Test
    fun `given a total-only token when active is granted then the token is reissued`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            // Completed, but the token says it only ever covered total calories.
            database.syncStateDao().upsert(
                com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity(
                    dataType = HealthDataType.CALORIES,
                    changesToken = "old",
                    tokenObtainedAtEpochMs = 0,
                    lastSuccessAtEpochMs = now.minusSeconds(86_400).toEpochMilli(),
                    initialSyncCompletedAtEpochMs = now.minusSeconds(86_400).toEpochMilli(),
                    importCursorEpochMs = null,
                    importWindowStartEpochMs = null,
                    importWindowEndEpochMs = null,
                    importTotalBlocks = null,
                    importCompletedBlocks = null,
                    permissionMissing = false,
                    tokenRecordClasses = "CALORIES_TOTAL",
                    lastError = null,
                    consecutiveFailures = 0,
                ),
            )
            val source =
                Source(
                    records =
                        listOf(
                            calories("total", CaloriesKind.TOTAL),
                            calories("active", CaloriesKind.ACTIVE),
                        ),
                )

            val result = synced(database, source)

            assertTrue(result is TypeSyncResult.Synced)
            assertEquals(1, source.tokenRequests)
            assertEquals("CALORIES_ACTIVE,CALORIES_TOTAL", store.get(HealthDataType.CALORIES)?.tokenRecordClasses)
            // Both kinds were read, so the active row exists instead of being silently ignored.
            assertEquals(2, database.caloriesDao().countRecords())
            database.close()
        }
}
