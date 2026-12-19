package com.ruizurraca.healthmanager.core.data.sync

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateApplier
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateSyncer
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.healthconnect.HcAvailability
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcHeartRateRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcHeartRateSample
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord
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
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Heart rate was the type that only ever re-read the last 24 hours: the token was requested and
 * thrown away, so deletion was invisible, anything older than a day was lost and more than one page
 * was truncated. These assert the stored state after each run.
 */
@RunWith(RobolectricTestRunner::class)
class HeartRateSyncTest {
    private val now = Instant.parse("2026-12-16T12:00:00Z")
    private val utc = ZoneId.of("UTC")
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

    private fun series(
        id: String,
        start: Instant,
        lastModified: Instant = now.minusSeconds(60),
    ) = HcHeartRateRecord(
        id = id,
        lastModified = lastModified,
        originPackage = "com.watch",
        start = start,
        startOffsetSeconds = 0,
        end = start.plusSeconds(3_600),
        endOffsetSeconds = 0,
        samples = listOf(HcHeartRateSample(start.plusSeconds(600), 60)),
    )

    private class Source(
        private val readPages: List<HcRecordsPage> = emptyList(),
        private val changesPages: List<HcChangesPage> = emptyList(),
    ) : HealthConnectDataSource by FailingSource() {
        var tokenRequests = 0
        var changesCalls = 0
        var lastReadWindow: TimeWindow? = null

        override suspend fun availability() = HcAvailability.AVAILABLE

        override suspend fun grantedPermissions(): Set<String> = setOf(HeartRateSyncer.PERMISSION_READ_HEART_RATE)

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
            lastReadWindow = window
            val index = pageToken?.toInt() ?: 0
            return readPages.getOrElse(index) { HcRecordsPage(emptyList(), null) }
        }

        override suspend fun changes(
            type: HealthDataType,
            token: String,
        ): HcChangesPage {
            val page =
                changesPages.getOrElse(
                    changesCalls,
                ) { HcChangesPage(emptyList(), emptyList(), token, false, false) }
            changesCalls++
            return page
        }
    }

    private fun syncer(
        database: HealthDatabase,
        source: HealthConnectDataSource,
        applier: HeartRateApplier = HeartRateApplier(access(database), nowEpochMs = { now.toEpochMilli() }) { utc },
    ) = HeartRateSyncer(
        dataSource = source,
        store = SyncStateStore(access(database)),
        applySamples = { page -> applier.apply(page) },
        applyChanges = { page -> applier.apply(page) },
        resolveDays = { },
        idsInWindow = { start, end -> database.heartRateDao().seriesIdsInWindow(start, end) },
        mapper = SyncExceptionMapper { },
        clock = clock,
        grantedPermissions = { setOf(HeartRateSyncer.PERMISSION_READ_HEART_RATE) },
    )

    @Test
    fun `given an initial import then the token is persisted with its classes`() =
        runTest {
            val database = db()
            val source = Source(readPages = listOf(HcRecordsPage(listOf(series("s1", now.minusSeconds(3_600))), null)))

            syncer(database, source).sync("manual")

            val state = SyncStateStore(access(database)).get(HealthDataType.HEART_RATE)
            assertEquals("fresh", state?.changesToken)
            assertEquals("HEART_RATE", state?.tokenRecordClasses)
            assertEquals(1, database.heartRateDao().countSamples())
            database.close()
        }

    @Test
    fun `given a changes page with a deletion then the series and its day are removed`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            database.syncStateDao().upsert(
                com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity(
                    dataType = HealthDataType.HEART_RATE,
                    changesToken = "token",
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
            HeartRateApplier(access(database), nowEpochMs = { now.toEpochMilli() }) { utc }
                .apply(HcRecordsPage(listOf(series("gone", now.minusSeconds(7_200))), null))
            val source =
                Source(
                    changesPages =
                        listOf(HcChangesPage(emptyList(), listOf("gone"), "next", false, false)),
                )

            syncer(database, source).sync("manual")

            assertEquals(0, database.heartRateDao().countSamples())
            assertEquals("next", store.get(HealthDataType.HEART_RATE)?.changesToken)
            // The run drains the queue itself: the deletion's day was resolved, not left behind.
            assertEquals(emptyList(), store.pendingDirtyDays(HealthDataType.HEART_RATE))
            database.close()
        }

    @Test
    fun `given data from two days ago then the incremental page delivers it instead of a 24-hour read`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            database.syncStateDao().upsert(
                com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity(
                    dataType = HealthDataType.HEART_RATE,
                    changesToken = "token",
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
            val twoDaysAgo = now.minusSeconds(2 * 86_400)
            val source =
                Source(
                    changesPages =
                        listOf(HcChangesPage(listOf(series("old", twoDaysAgo)), emptyList(), "next", false, false)),
                )

            syncer(database, source).sync("manual")

            // The old incremental read a fixed last-24-hours window and never saw this record.
            assertEquals(1, database.heartRateDao().countSamples())
            assertNull(source.lastReadWindow)
            database.close()
        }

    @Test
    fun `given an older lastModified then the newer stored series is not overwritten`() =
        runTest {
            val database = db()
            val applier = HeartRateApplier(access(database), nowEpochMs = { now.toEpochMilli() }) { utc }
            val start = now.minusSeconds(3_600)
            applier.apply(HcRecordsPage(listOf(series("s1", start, lastModified = now)), null))

            // A late page carrying an older version of the same series must be skipped.
            applier.apply(HcRecordsPage(listOf(series("s1", start, lastModified = now.minusSeconds(600))), null))

            val stored = database.heartRateDao().samplesForDates(listOf(LocalDate.of(2026, 12, 16)))
            assertEquals(1, stored.size)
            assertEquals(
                now.toEpochMilli(),
                database
                    .heartRateDao()
                    .findSeriesVersions(listOf("s1"))
                    .single()
                    .lastModifiedEpochMs,
            )
            database.close()
        }

    @Test
    fun `given a crash between apply and resolve then the day stays in dirty_day`() =
        runTest {
            val database = db()
            val applier = HeartRateApplier(access(database), nowEpochMs = { now.toEpochMilli() }) { utc }

            // Only the apply runs; the resolve step never happens, as after a process death.
            applier.apply(HcRecordsPage(listOf(series("s1", now.minusSeconds(3_600))), null))

            val pending = SyncStateStore(access(database)).pendingDirtyDays(HealthDataType.HEART_RATE)
            assertTrue(pending.contains(LocalDate.of(2026, 12, 16)))
            assertNotNull(database.heartRateDao().countSamples())
            database.close()
        }
}
