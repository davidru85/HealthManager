package com.ruizurraca.healthmanager.core.data.sync.heartrate

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.access.DatabaseOpener
import com.ruizurraca.healthmanager.core.database.access.LazyDatabaseAccess
import com.ruizurraca.healthmanager.core.database.entity.HeartRateSeriesEntity
import com.ruizurraca.healthmanager.core.healthconnect.HcAvailability
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDailyAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDurationAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcHeartRateRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcHeartRateSample
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A deletion or an edit on a day that was already condensed: the buckets were computed from samples
 * that no longer exist (or changed), so the day has to be read again before the page is applied
 * (P16-11, decision D02).
 */
@RunWith(RobolectricTestRunner::class)
class CondensedDayRefreshTest {
    private fun database(): HealthDatabase =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    private fun access(db: HealthDatabase): DatabaseAccess = LazyDatabaseAccess(DatabaseOpener { db })

    private val utc = ZoneId.of("UTC")
    private val condensedDay = LocalDate.of(2026, 11, 15)

    /** A day with a bucket for 10:00 and no samples: it was condensed. */
    private suspend fun seedCondensedDay(db: HealthDatabase) {
        db.heartRateDao().upsertSeries(
            listOf(
                HeartRateSeriesEntity(
                    hcId = "s1",
                    startEpochMs = Instant.parse("2026-11-15T09:30:00Z").toEpochMilli(),
                    startOffsetSeconds = 0,
                    endEpochMs = Instant.parse("2026-11-15T10:30:00Z").toEpochMilli(),
                    endOffsetSeconds = 0,
                    originPackage = "com.test",
                    lastModifiedEpochMs = 1,
                    localDateStart = condensedDay,
                    localDateEnd = condensedDay,
                ),
            ),
        )
        db.heartRateRetentionDao().insertBuckets(
            listOf(
                com.ruizurraca.healthmanager.core.database.entity.HeartRateBucketEntity(
                    originPackage = "com.test",
                    bucketStartEpochMs = Instant.parse("2026-11-15T10:00:00Z").toEpochMilli(),
                    localDate = condensedDay,
                    minBpm = 60,
                    bpmSum = 60,
                    avgBpm = 60,
                    maxBpm = 60,
                    samplesCount = 1,
                ),
            ),
        )
    }

    private fun refresher(
        db: HealthDatabase,
        source: HealthConnectDataSource,
        history: Boolean = true,
    ) = CondensedDayRefresher(
        dataSource = source,
        databaseAccess = access(db),
        historyGranted = { history },
        zone = { utc },
        nowEpochMs = { 1L },
    )

    /** A read of the day that returns whatever series the test puts in it. */
    private class DaySource(
        var records: List<HcRecord> = emptyList(),
        var failure: Throwable? = null,
    ) : HealthConnectDataSource {
        var reads = 0

        override suspend fun availability(): HcAvailability = HcAvailability.AVAILABLE

        override suspend fun grantedPermissions(): Set<String> = emptySet()

        override suspend fun isBackgroundReadAvailable(): Boolean = false

        override suspend fun isHistoryReadAvailable(): Boolean = false

        override suspend fun changesToken(
            type: HealthDataType,
            recordClasses: Set<HcRecordClass>,
        ): String = "token"

        override suspend fun changes(
            type: HealthDataType,
            token: String,
        ): HcChangesPage = HcChangesPage(emptyList(), emptyList(), token, hasMore = false, tokenExpired = false)

        override suspend fun read(
            type: HealthDataType,
            window: TimeWindow,
            pageToken: String?,
            recordClasses: Set<HcRecordClass>,
        ): HcRecordsPage {
            reads += 1
            failure?.let { throw it }
            return HcRecordsPage(records = records, nextPageToken = null)
        }

        override suspend fun aggregateDaily(
            type: HealthDataType,
            days: ClosedRange<LocalDate>,
            recordClasses: Set<HcRecordClass>,
        ): List<HcDailyAggregate> = emptyList()

        override suspend fun aggregateHourly(
            type: HealthDataType,
            start: java.time.LocalDateTime,
            endExclusive: java.time.LocalDateTime,
            recordClasses: Set<HcRecordClass>,
        ): List<HcDurationAggregate> = emptyList()

        override suspend fun revokeAllPermissions() = Unit
    }

    private fun series(
        id: String,
        samples: List<Pair<Instant, Int>>,
    ) = HcHeartRateRecord(
        id = id,
        lastModified = Instant.parse("2026-12-16T00:00:00Z"),
        originPackage = "com.test",
        start = samples.first().first,
        startOffsetSeconds = 0,
        end = samples.last().first,
        endOffsetSeconds = 0,
        samples = samples.map { HcHeartRateSample(time = it.first, bpm = it.second) },
    )

    @Test
    fun `given a condensed day when its series is deleted then the summary comes from the re-read`() =
        runTest {
            val db = database()
            seedCondensedDay(db)
            // The re-read no longer has the deleted series: only its neighbours remain.
            val source =
                DaySource(
                    records =
                        listOf(
                            series(
                                id = "s2",
                                samples =
                                    listOf(
                                        Instant.parse("2026-11-15T10:01:00Z") to 90,
                                        Instant.parse("2026-11-15T10:02:00Z") to 120,
                                    ),
                            ),
                        ),
                )

            val refreshed = refresher(db, source).refresh(records = emptyList(), deletedIds = listOf("s1"))

            assertEquals(setOf(condensedDay), refreshed)
            val buckets = db.heartRateRetentionDao().bucketsOn(condensedDay)
            assertEquals(1, buckets.size)
            assertEquals(2, buckets.single().samplesCount)
            assertEquals(210, buckets.single().bpmSum)
            db.close()
        }

    @Test
    fun `given a condensed day when a series is edited then the new values replace the buckets`() =
        runTest {
            val db = database()
            seedCondensedDay(db)
            val source =
                DaySource(
                    records =
                        listOf(
                            series(
                                id = "s1",
                                samples = listOf(Instant.parse("2026-11-15T10:03:00Z") to 100),
                            ),
                        ),
                )

            refresher(db, source)
                .refresh(
                    records =
                        listOf(
                            series(
                                id = "s1",
                                samples = listOf(Instant.parse("2026-11-15T10:03:00Z") to 100),
                            ),
                        ),
                    deletedIds = emptyList(),
                )

            val buckets = db.heartRateRetentionDao().bucketsOn(condensedDay)
            assertEquals(1, buckets.size)
            assertEquals(100, buckets.single().bpmSum)
            assertEquals(1, buckets.single().samplesCount)
            db.close()
        }

    @Test
    fun `given no history permission when a series is deleted then the buckets are unchanged`() =
        runTest {
            val db = database()
            seedCondensedDay(db)
            val source = DaySource()

            val refreshed =
                refresher(db, source, history = false).refresh(records = emptyList(), deletedIds = listOf("s1"))

            assertEquals(emptySet(), refreshed)
            assertEquals(0, source.reads)
            assertEquals(
                60,
                db
                    .heartRateRetentionDao()
                    .bucketsOn(condensedDay)
                    .single()
                    .bpmSum,
            )
            db.close()
        }

    @Test
    fun `given the re-read throws then the buckets are unchanged`() =
        runTest {
            val db = database()
            seedCondensedDay(db)
            val source = DaySource(failure = java.io.IOException("read failed"))

            val outcome =
                runCatching {
                    refresher(db, source).refresh(records = emptyList(), deletedIds = listOf("s1"))
                }

            assertEquals(true, outcome.isFailure)
            assertEquals(
                60,
                db
                    .heartRateRetentionDao()
                    .bucketsOn(condensedDay)
                    .single()
                    .bpmSum,
            )
            db.close()
        }

    @Test
    fun `given a day with no buckets when a series is deleted then no read happens`() =
        runTest {
            val db = database()
            db.heartRateDao().upsertSeries(
                listOf(
                    HeartRateSeriesEntity(
                        hcId = "s1",
                        startEpochMs = 0,
                        startOffsetSeconds = 0,
                        endEpochMs = 1,
                        endOffsetSeconds = 0,
                        originPackage = "com.test",
                        lastModifiedEpochMs = 1,
                        localDateStart = condensedDay,
                        localDateEnd = condensedDay,
                    ),
                ),
            )
            val source = DaySource()

            val refreshed = refresher(db, source).refresh(records = emptyList(), deletedIds = listOf("s1"))

            assertEquals(emptySet(), refreshed)
            assertEquals(0, source.reads)
            db.close()
        }

    @Test
    fun `given the same page applied twice then the database is the same`() =
        runTest {
            val db = database()
            seedCondensedDay(db)
            val source =
                DaySource(
                    records =
                        listOf(
                            series(
                                id = "s2",
                                samples = listOf(Instant.parse("2026-11-15T10:01:00Z") to 90),
                            ),
                        ),
                )
            val refresher = refresher(db, source)

            refresher.refresh(records = emptyList(), deletedIds = listOf("s1"))
            val first = db.heartRateRetentionDao().bucketsOn(condensedDay).map { it.bpmSum to it.samplesCount }
            refresher.refresh(records = emptyList(), deletedIds = listOf("s1"))
            val second = db.heartRateRetentionDao().bucketsOn(condensedDay).map { it.bpmSum to it.samplesCount }

            assertEquals(first, second)
            db.close()
        }
}
