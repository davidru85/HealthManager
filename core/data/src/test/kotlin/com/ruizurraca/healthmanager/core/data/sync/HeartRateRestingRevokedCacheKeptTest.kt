package com.ruizurraca.healthmanager.core.data.sync

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateDayResolver
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateSyncer
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.RoomTransactionRunner
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.entity.RestingHeartRateEntity
import com.ruizurraca.healthmanager.core.database.model.ApplyResult
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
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

/**
 * ADR-015 and SC-48: losing the **optional** resting grant is not a retention question. The cached
 * resting value has to survive the re-issued token, and the type must keep the required grant's
 * primary state. Deleting the rows would silently drop a value the user already had.
 */
@RunWith(RobolectricTestRunner::class)
class HeartRateRestingRevokedCacheKeptTest {
    private val now = Instant.parse("2026-12-16T12:00:00Z")
    private val day = LocalDate.of(2026, 12, 16)

    private fun access(database: HealthDatabase) =
        object : DatabaseAccess {
            override suspend fun <T> read(block: suspend (HealthDatabase) -> T): T = block(database)

            override suspend fun <T> write(block: suspend (HealthDatabase) -> T): T = block(database)

            override fun <T> observe(query: (HealthDatabase) -> Flow<T>): Flow<T> = query(database)
        }

    /** One empty page, then no changes: the run succeeds and touches nothing it was not given. */
    private class Source : HealthConnectDataSource by FailingSource() {
        override suspend fun changesToken(
            type: HealthDataType,
            recordClasses: Set<HcRecordClass>,
        ): String = "fresh"

        override suspend fun read(
            type: HealthDataType,
            window: TimeWindow,
            pageToken: String?,
            recordClasses: Set<HcRecordClass>,
        ): HcRecordsPage = HcRecordsPage(records = emptyList(), nextPageToken = null)
    }

    private suspend fun prepared(): HealthDatabase {
        val database =
            Room
                .inMemoryDatabaseBuilder<HealthDatabase>()
                .setDriver(AndroidSQLiteDriver())
                .build()
        val type = HealthDataType.HEART_RATE
        SyncStateStore(access(database)).apply {
            saveToken(type, "old", now, setOf(HcRecordClass.HEART_RATE, HcRecordClass.RESTING_HEART_RATE))
            markInitialCompleted(type, now)
        }
        database.restingHeartRateDao().upsert(
            listOf(
                RestingHeartRateEntity(
                    hcId = "resting-1",
                    timeEpochMs = now.toEpochMilli(),
                    zoneOffsetSeconds = 0,
                    bpm = 58,
                    originPackage = "com.test",
                    lastModifiedEpochMs = 1_000,
                    localDate = day,
                ),
            ),
        )
        // The row a previous sync wrote from that reading, and a day already queued for recompute
        // as the revocation itself would leave it: the resync has to redo the day and find the value.
        database.heartRateDao().upsertDaily(
            listOf(
                com.ruizurraca.healthmanager.core.database.entity.DailyHeartRateEntity(
                    localDate = day,
                    minBpm = null,
                    avgBpm = null,
                    maxBpm = null,
                    restingBpm = 58,
                    samplesCount = 0,
                    computedAtEpochMs = 1_000,
                ),
            ),
        )
        database.dirtyDayDao().enqueue(
            listOf(
                com.ruizurraca.healthmanager.core.database.entity.DirtyDayEntity(
                    HealthDataType.HEART_RATE,
                    day,
                    now.toEpochMilli(),
                ),
            ),
        )
        return database
    }

    private fun syncer(
        database: HealthDatabase,
        store: SyncStateStore,
    ): HeartRateSyncer {
        val clock = Clock.fixed(now, ZoneOffset.UTC)
        val resolver =
            HeartRateDayResolver(
                heartRateDao = database.heartRateDao(),
                restingHeartRateDao = database.restingHeartRateDao(),
                sourcePriorityDao = database.sourcePriorityDao(),
                transactionRunner = RoomTransactionRunner(database),
                clock = clock,
            )
        return HeartRateSyncer(
            dataSource = Source(),
            store = store,
            applySamples = { ApplyResult(0, 0, 0, emptySet()) },
            applyChanges = { ApplyResult(0, 0, 0, emptySet()) },
            resolveDays = { days -> resolver.resolve(days) },
            idsInWindow = { _, _ -> emptyList() },
            mapper = SyncExceptionMapper { },
            clock = clock,
            grantedPermissions = { setOf(HeartRateSyncer.PERMISSION_READ_HEART_RATE) },
        )
    }

    @Test
    fun `given the optional resting grant is revoked then the cached resting value stays`() =
        runTest {
            val database = prepared()
            val store = SyncStateStore(access(database))

            // The grant is gone, so the token is re-issued without the resting class and the
            // re-read returns nothing at all.
            syncer(database, store).sync("manual")

            // The reading is still there and the day still carries its value...
            assertEquals(listOf(58), database.restingHeartRateDao().bpmsOn(day))
            assertEquals(
                58,
                database
                    .heartRateDao()
                    .dailySnapshot(listOf(day))
                    .single()
                    .restingBpm,
            )
            // ...and the token no longer claims the resting class.
            assertEquals(
                listOf(HcRecordClass.HEART_RATE.name),
                store.get(HealthDataType.HEART_RATE)?.tokenRecordClasses?.split(","),
            )
            database.close()
        }
}
