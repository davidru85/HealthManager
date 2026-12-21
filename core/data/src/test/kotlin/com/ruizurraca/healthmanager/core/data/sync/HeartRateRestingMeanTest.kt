package com.ruizurraca.healthmanager.core.data.sync

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateApplier
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateDayResolver
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.RoomTransactionRunner
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.access.DatabaseOpener
import com.ruizurraca.healthmanager.core.database.access.LazyDatabaseAccess
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRestingHeartRateRecord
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
import kotlin.test.assertNull

/**
 * The resting-heart-rate rule (P5-14, ADR-027): the day's resting value is the **mean of every resting
 * reading stored for that day**, half-up, so three readings of 52, 58 and 63 answer 58.
 *
 * The three values are the point of the test: latest (63), lowest (52) and first (52) all disagree with
 * the mean, so a rule that quietly changed to one of them fails here.
 */
@RunWith(RobolectricTestRunner::class)
class HeartRateRestingMeanTest {
    private val day = LocalDate.of(2026, 12, 14)
    private val utc = ZoneId.of("UTC")

    private fun db(): HealthDatabase =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    private fun access(db: HealthDatabase): DatabaseAccess = LazyDatabaseAccess(DatabaseOpener { db })

    private fun applier(db: HealthDatabase) = HeartRateApplier(access(db), nowEpochMs = { 0L }) { utc }

    private fun resolver(db: HealthDatabase) =
        HeartRateDayResolver(
            db.heartRateDao(),
            db.restingHeartRateDao(),
            db.sourcePriorityDao(),
            RoomTransactionRunner(db),
            Clock.fixed(Instant.parse("2026-12-15T00:00:00Z"), ZoneOffset.UTC),
        )

    private fun resting(
        id: String,
        hour: Int,
        bpm: Int,
    ) = HcRestingHeartRateRecord(
        id = id,
        lastModified = Instant.parse("2026-12-15T00:00:00Z"),
        originPackage = "com.test.watch",
        time = Instant.parse("2026-12-14T%02d:00:00Z".format(hour)),
        offsetSeconds = 0,
        bpm = bpm,
    )

    private fun page(vararg records: HcRecord) = HcRecordsPage(records = records.toList(), nextPageToken = null)

    @Test
    fun `given three resting readings on a day then the summary carries their mean`() =
        runTest {
            val db = db()
            applier(db).apply(page(resting("r1", 7, 52), resting("r2", 13, 58), resting("r3", 22, 63)))

            resolver(db).resolve(setOf(day))

            val row = db.heartRateDao().dailySnapshot(listOf(day)).single()
            // (52 + 58 + 63) / 3 = 57.67, half-up 58. Latest would be 63 and lowest 52.
            assertEquals(58, row.restingBpm)
            // A resting-only day has no sample statistics, and that is not the same as zero.
            assertEquals(0, row.samplesCount)
            assertNull(row.minBpm)
            assertNull(row.avgBpm)
            assertNull(row.maxBpm)
            db.close()
        }

    @Test
    fun `given two readings whose mean is a half then it rounds up`() =
        runTest {
            val db = db()
            applier(db).apply(page(resting("r1", 7, 60), resting("r2", 20, 61)))

            resolver(db).resolve(setOf(day))

            assertEquals(
                61,
                db
                    .heartRateDao()
                    .dailySnapshot(listOf(day))
                    .single()
                    .restingBpm,
            )
            db.close()
        }

    @Test
    fun `given sample summaries too then the resting value is carried beside them`() =
        runTest {
            val db = db()
            val samples =
                com.ruizurraca.healthmanager.core.healthconnect.dto.HcHeartRateRecord(
                    id = "s1",
                    lastModified = Instant.parse("2026-12-15T00:00:00Z"),
                    originPackage = "com.test.watch",
                    start = Instant.parse("2026-12-14T10:00:00Z"),
                    startOffsetSeconds = 0,
                    end = Instant.parse("2026-12-14T11:00:00Z"),
                    endOffsetSeconds = 0,
                    samples =
                        listOf(
                            com.ruizurraca.healthmanager.core.healthconnect.dto.HcHeartRateSample(
                                time = Instant.parse("2026-12-14T10:30:00Z"),
                                bpm = 90,
                            ),
                        ),
                )
            applier(db).apply(page(samples, resting("r1", 7, 50), resting("r2", 23, 60)))

            resolver(db).resolve(setOf(day))

            val row = db.heartRateDao().dailySnapshot(listOf(day)).single()
            assertEquals(1, row.samplesCount)
            assertEquals(90, row.avgBpm)
            assertEquals(55, row.restingBpm)
            db.close()
        }

    @Test
    fun `given the only resting reading of a day is deleted then the value goes with it`() =
        runTest {
            val db = db()
            applier(db).apply(page(resting("r1", 7, 52)))
            resolver(db).resolve(setOf(day))

            val deleted =
                applier(db).apply(
                    HcChangesPage(
                        upserts = emptyList(),
                        deletedIds = listOf("r1"),
                        nextToken = "t",
                        hasMore = false,
                        tokenExpired = false,
                    ),
                )
            resolver(db).resolve(deleted.dirtyDays)

            assertEquals(setOf(day), deleted.dirtyDays)
            assertEquals(emptyList(), db.heartRateDao().dailySnapshot(listOf(day)))
            db.close()
        }
}
