package com.ruizurraca.healthmanager.core.data.sync.heartrate

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.access.DatabaseOpener
import com.ruizurraca.healthmanager.core.database.access.LazyDatabaseAccess
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcHeartRateRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcHeartRateSample
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The heart-rate block: a series and its samples land together, every sample keeps its own day, and
 * a deletion reports the days it used to occupy so the summary can clear them.
 */
@RunWith(RobolectricTestRunner::class)
class HeartRateApplierTest {
    private fun database(): HealthDatabase =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    private fun access(db: HealthDatabase): DatabaseAccess = LazyDatabaseAccess(DatabaseOpener { db })

    private val utc = ZoneId.of("UTC")

    private fun series(
        id: String = "s1",
        start: Instant = Instant.parse("2026-12-16T22:00:00Z"),
        offset: Int? = 0,
        samples: List<Instant> = listOf(Instant.parse("2026-12-16T22:30:00Z")),
    ) = HcHeartRateRecord(
        id = id,
        lastModified = Instant.parse("2026-12-16T23:00:00Z"),
        originPackage = "com.test",
        start = start,
        startOffsetSeconds = offset,
        end = start.plusSeconds(3_600),
        endOffsetSeconds = offset,
        samples = samples.map { HcHeartRateSample(time = it, bpm = 60) },
    )

    private fun page(vararg records: HcRecord) = HcRecordsPage(records = records.toList(), nextPageToken = null)

    @Test
    fun `given one series then its header and samples are stored together`() =
        runTest {
            val db = database()
            val applier = HeartRateApplier(access(db), nowEpochMs = { 0L }) { utc }

            val result = applier.apply(page(series()))

            assertEquals(1, result.written)
            assertEquals(1, db.heartRateDao().samplesForDates(listOf(LocalDate.of(2026, 12, 16))).size)
        }

    @Test
    fun `given a sample in another offset then it belongs to the day the writer saw`() =
        runTest {
            val db = database()
            val applier = HeartRateApplier(access(db), nowEpochMs = { 0L }) { utc }
            // 23:30Z with a +2h offset is 01:30 on the 17th for the writer.
            val record =
                series(
                    start = Instant.parse("2026-12-16T22:30:00Z"),
                    offset = 7_200,
                    samples = listOf(Instant.parse("2026-12-16T23:30:00Z")),
                )

            applier.apply(page(record))

            assertEquals(1, db.heartRateDao().samplesForDates(listOf(LocalDate.of(2026, 12, 17))).size)
        }

    @Test
    fun `given a null offset then the device zone decides the day`() =
        runTest {
            val db = database()
            val tokyo = ZoneId.of("Asia/Tokyo")
            val applier = HeartRateApplier(access(db), nowEpochMs = { 0L }) { tokyo }
            val record =
                series(
                    start = Instant.parse("2026-12-16T22:00:00Z"),
                    offset = null,
                    samples = listOf(Instant.parse("2026-12-16T23:30:00Z")),
                )

            applier.apply(page(record))

            assertEquals(1, db.heartRateDao().samplesForDates(listOf(LocalDate.of(2026, 12, 17))).size)
        }

    @Test
    fun `given a re-upsert then the old samples are replaced, not merged`() =
        runTest {
            val db = database()
            val applier = HeartRateApplier(access(db), nowEpochMs = { 0L }) { utc }
            applier.apply(page(series(samples = listOf(Instant.parse("2026-12-16T22:30:00Z")))))

            applier.apply(
                page(
                    series(
                        samples =
                            listOf(
                                Instant.parse("2026-12-16T22:40:00Z"),
                                Instant.parse("2026-12-16T22:50:00Z"),
                            ),
                    ),
                ),
            )

            assertEquals(2, db.heartRateDao().samplesForDates(listOf(LocalDate.of(2026, 12, 16))).size)
        }

    @Test
    fun `given a day that already has buckets then a re-imported old sample is not merged again`() =
        runTest {
            val db = database()
            val cutoff = Instant.parse("2026-11-16T00:00:00Z")
            val applier =
                HeartRateApplier(
                    access(db),
                    nowEpochMs = { Instant.parse("2026-12-16T00:00:00Z").toEpochMilli() },
                    retentionCutoffEpochMs = { cutoff.toEpochMilli() },
                ) { utc }
            // The day was condensed earlier: its bucket already counts that sample.
            db.heartRateDao().upsertDaily(emptyList())
            db.heartRateRetentionDao().insertBuckets(
                listOf(
                    com.ruizurraca.healthmanager.core.database.entity.HeartRateBucketEntity(
                        originPackage = "com.test",
                        bucketStartEpochMs = Instant.parse("2026-11-15T10:00:00Z").toEpochMilli(),
                        localDate = LocalDate.of(2026, 11, 15),
                        minBpm = 60,
                        bpmSum = 60,
                        avgBpm = 60,
                        maxBpm = 60,
                        samplesCount = 1,
                    ),
                ),
            )
            val oldRecord =
                series(
                    id = "s-old",
                    start = Instant.parse("2026-11-15T09:30:00Z"),
                    samples = listOf(Instant.parse("2026-11-15T10:00:00Z")),
                )

            applier.apply(page(oldRecord))

            // Bucketing the same sample again doubles its count; the sample must be skipped.
            assertEquals(0, db.heartRateDao().countSamples())
            db.close()
        }

    @Test
    fun `given a deletion then the days it occupied are reported dirty`() =
        runTest {
            val db = database()
            val applier = HeartRateApplier(access(db), nowEpochMs = { 0L }) { utc }
            applier.apply(page(series()))

            // A changes page carries ids only: the record type is absent, so the id is a deletion.
            val result =
                applier.apply(
                    com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage(
                        upserts = emptyList(),
                        deletedIds = listOf("s1"),
                        nextToken = "t",
                        hasMore = false,
                        tokenExpired = false,
                    ),
                )

            assertEquals(1, result.deleted)
            assertEquals(setOf(LocalDate.of(2026, 12, 16)), result.dirtyDays)
            assertEquals(emptyList(), db.heartRateDao().samplesForDates(listOf(LocalDate.of(2026, 12, 16))))
            assertEquals(emptyList(), db.heartRateDao().seriesDates("s1"))
        }

    @Test
    fun `given a late new sample on a condensed day then it is bucketed once`() =
        runTest {
            val db = database()
            val cutoff = Instant.parse("2026-11-16T00:00:00Z")
            val applier =
                HeartRateApplier(
                    access(db),
                    nowEpochMs = { Instant.parse("2026-12-16T00:00:00Z").toEpochMilli() },
                    retentionCutoffEpochMs = { cutoff.toEpochMilli() },
                ) { utc }
            db.heartRateRetentionDao().insertBuckets(
                listOf(
                    com.ruizurraca.healthmanager.core.database.entity.HeartRateBucketEntity(
                        originPackage = "com.test",
                        bucketStartEpochMs = Instant.parse("2026-11-15T10:00:00Z").toEpochMilli(),
                        localDate = LocalDate.of(2026, 11, 15),
                        minBpm = 60,
                        bpmSum = 60,
                        avgBpm = 60,
                        maxBpm = 60,
                        samplesCount = 1,
                    ),
                ),
            )
            val lateRecord =
                series(
                    id = "s-late",
                    start = Instant.parse("2026-11-15T14:00:00Z"),
                    samples = listOf(Instant.parse("2026-11-15T14:00:00Z")),
                )

            val first = applier.apply(page(lateRecord))
            applier.apply(page(lateRecord))

            val buckets = db.heartRateRetentionDao().bucketsOn(LocalDate.of(2026, 11, 15))
            assertEquals(listOf(1, 1), buckets.map { it.samplesCount })
            assertEquals(0, db.heartRateDao().countSamples())
            assertEquals(setOf(LocalDate.of(2026, 11, 15)), first.dirtyDays)
            db.close()
        }

    private fun manySeries(count: Int): List<HcRecord> =
        (0 until count).map { index ->
            val start = Instant.parse("2026-12-16T00:00:00Z").plusSeconds(index * 600L)
            series(
                id = "s-$index",
                start = start,
                samples = listOf(start.plusSeconds(60)),
            )
        }

    private suspend fun dayQueued(
        db: HealthDatabase,
        date: LocalDate,
    ): Boolean =
        db.dirtyDayDao().pending(com.ruizurraca.healthmanager.core.model.HealthDataType.HEART_RATE).contains(date)

    @Test
    fun `given 120 series when the zone lambda throws on its fourth call then two chunks are stored`() =
        runTest {
            val db = database()
            var calls = 0
            val applier =
                HeartRateApplier(
                    access(db),
                    nowEpochMs = { 0L },
                    // Call 1 is the split, calls 2 and 3 the first two 50-series chunks.
                    zone = {
                        calls += 1
                        if (calls == 4) error("chunk boundary")
                        utc
                    },
                )

            val outcome = runCatching { applier.apply(page(*manySeries(120).toTypedArray())) }

            assertEquals(true, outcome.isFailure)
            // Two 50-series chunks committed; the third never started.
            assertEquals(2 * 50, db.heartRateRetentionDao().countSeries())
            assertEquals(2 * 50, db.heartRateDao().countSamples())
            // 50 series over 25 ten-minute steps; every touched day is queued by its own chunk.
            assertEquals(true, dayQueued(db, LocalDate.of(2026, 12, 16)))
            db.close()
        }

    @Test
    fun `given 120 series when applied twice then the database is the same`() =
        runTest {
            val db = database()
            val applier = HeartRateApplier(access(db), nowEpochMs = { 0L }) { utc }
            val records = manySeries(120).toTypedArray()

            applier.apply(page(*records))
            val first = db.heartRateDao().countSamples() to db.heartRateRetentionDao().countSeries()
            applier.apply(page(*records))

            assertEquals(first, db.heartRateDao().countSamples() to db.heartRateRetentionDao().countSeries())
            assertEquals(120, first.second)
            db.close()
        }

    @Test
    fun `given two late series of one origin and slot at positions 0 and 60 then the bucket counts both`() =
        runTest {
            val db = database()
            val cutoff = Instant.parse("2026-11-16T00:00:00Z")
            val applier =
                HeartRateApplier(
                    access(db),
                    nowEpochMs = { Instant.parse("2026-12-16T00:00:00Z").toEpochMilli() },
                    retentionCutoffEpochMs = { cutoff.toEpochMilli() },
                ) { utc }
            // A condensed day, so the slot at 10:00 already has a bucket for this origin.
            db.heartRateRetentionDao().insertBuckets(
                listOf(
                    com.ruizurraca.healthmanager.core.database.entity.HeartRateBucketEntity(
                        originPackage = "com.test",
                        // A different slot: it makes the day condensed without counting these samples.
                        bucketStartEpochMs = Instant.parse("2026-11-15T12:00:00Z").toEpochMilli(),
                        localDate = LocalDate.of(2026, 11, 15),
                        minBpm = 60,
                        bpmSum = 60,
                        avgBpm = 60,
                        maxBpm = 60,
                        samplesCount = 1,
                    ),
                ),
            )
            // Both samples land in the 5-minute slot that starts at 10:00, on a day already condensed.
            val first = Instant.parse("2026-11-15T10:01:00Z")
            val second = Instant.parse("2026-11-15T10:04:00Z")
            val slotBucket = Instant.parse("2026-11-15T10:00:00Z").toEpochMilli()
            val lateRecords =
                (0 until 120).map { index ->
                    // One sample per series, every series in the same origin and slot.
                    series(id = "late-$index", start = first, samples = listOf(first))
                } +
                    (0 until 120).map { index ->
                        series(id = "late-b-$index", start = second, samples = listOf(second))
                    }

            applier.apply(page(*lateRecords.toTypedArray()))

            // Without the late grouping, a chunk boundary between the two series makes the second
            // find the first bucket and drop its sample: the count would stay 1.
            val buckets = db.heartRateRetentionDao().bucketsOn(LocalDate.of(2026, 11, 15))
            assertEquals(2, buckets.size)
            val slot = buckets.single { it.bucketStartEpochMs == slotBucket }
            assertEquals(240, slot.samplesCount)
            assertEquals(0, db.heartRateDao().samplesForDates(listOf(LocalDate.of(2026, 11, 15))).size)
            db.close()
        }

    @Test
    fun `given 120 deletions then every series is gone and every day is queued`() =
        runTest {
            val db = database()
            val applier = HeartRateApplier(access(db), nowEpochMs = { 0L }) { utc }
            applier.apply(page(*manySeries(120).toTypedArray()))

            val result =
                applier.apply(
                    com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage(
                        upserts = emptyList(),
                        deletedIds = (0 until 120).map { "s-$it" },
                        nextToken = "t",
                        hasMore = false,
                        tokenExpired = false,
                    ),
                )

            assertEquals(120, result.deleted)
            assertEquals(0, db.heartRateRetentionDao().countSeries())
            assertEquals(0, db.heartRateDao().countSamples())
            assertEquals(true, dayQueued(db, LocalDate.of(2026, 12, 16)))
            db.close()
        }
}
