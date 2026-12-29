package com.ruizurraca.healthmanager.core.data.sync

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateApplier
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateSyncer
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcHeartRateRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcHeartRateSample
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

/**
 * The syncer asks for a condensed day to be rebuilt before it applies the page that touched it, for
 * every apply path, and its days reach the run's dirty set (P16-11).
 */
@RunWith(RobolectricTestRunner::class)
class HeartRateCondensedRefreshWiringTest {
    private val now = Instant.parse("2026-12-16T12:00:00Z")

    private class Source(
        private val record: HcHeartRateRecord,
    ) : HealthConnectDataSource by FailingSource() {
        override suspend fun changesToken(
            type: HealthDataType,
            recordClasses: Set<HcRecordClass>,
        ): String = "token"

        override suspend fun read(
            type: HealthDataType,
            window: TimeWindow,
            pageToken: String?,
            recordClasses: Set<HcRecordClass>,
        ): HcRecordsPage = HcRecordsPage(listOf(record), null)

        override suspend fun changes(
            type: HealthDataType,
            token: String,
        ): HcChangesPage =
            HcChangesPage(
                upserts = listOf(record),
                deletedIds = emptyList(),
                nextToken = "token-2",
                hasMore = false,
                tokenExpired = false,
            )
    }

    private fun access(database: HealthDatabase) =
        object : DatabaseAccess {
            override suspend fun <T> read(block: suspend (HealthDatabase) -> T): T = block(database)

            override suspend fun <T> write(block: suspend (HealthDatabase) -> T): T = block(database)

            override fun <T> observe(query: (HealthDatabase) -> Flow<T>): Flow<T> = query(database)
        }

    private fun record() =
        HcHeartRateRecord(
            id = "s1",
            lastModified = Instant.parse("2026-12-12T00:00:00Z"),
            originPackage = "com.test",
            start = Instant.parse("2026-11-15T10:00:00Z"),
            startOffsetSeconds = 0,
            end = Instant.parse("2026-11-15T10:01:00Z"),
            endOffsetSeconds = 0,
            samples = listOf(HcHeartRateSample(Instant.parse("2026-11-15T10:00:00Z"), 70)),
        )

    @Test
    fun `given an incremental page when applied then the condensed day is refreshed first`() =
        runTest {
            val database =
                Room
                    .inMemoryDatabaseBuilder<HealthDatabase>()
                    .setDriver(AndroidSQLiteDriver())
                    .build()
            val store = SyncStateStore(access(database))
            // A completed type with a token: the run takes the incremental path.
            store.saveToken(HealthDataType.HEART_RATE, "token", now, setOf(HcRecordClass.HEART_RATE))
            store.markInitialCompleted(HealthDataType.HEART_RATE, now)
            val calls = mutableListOf<String>()
            val applier = HeartRateApplier(access(database), nowEpochMs = { now.toEpochMilli() }) { ZoneId.of("UTC") }
            val syncer =
                HeartRateSyncer(
                    dataSource = Source(record()),
                    store = store,
                    applySamples = { page ->
                        calls += "apply-samples"
                        applier.apply(page)
                    },
                    applyChanges = { page ->
                        calls += "apply-changes"
                        applier.apply(page)
                    },
                    resolveDays = { days -> calls += "resolve-${days.size}" },
                    mapper = SyncExceptionMapper { },
                    clock = Clock.fixed(now, ZoneOffset.UTC),
                    refreshCondensed = { records, deleted ->
                        calls += "refresh-${records.size}-${deleted.size}"
                        setOf(LocalDate.of(2026, 11, 15))
                    },
                )

            syncer.sync("manual")

            // The refresh must precede the apply, not follow it: the page's deleted series and its
            // old version are still stored at refresh time.
            assertEquals(listOf("refresh-1-0", "apply-changes"), calls.take(2))
            // The refreshed day joins the run's dirty set and is resolved with the rest.
            assertEquals(true, calls.contains("resolve-1"))
            database.close()
        }
}
