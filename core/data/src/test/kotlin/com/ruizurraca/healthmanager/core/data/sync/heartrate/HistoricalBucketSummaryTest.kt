package com.ruizurraca.healthmanager.core.data.sync.heartrate

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.RoomTransactionRunner
import com.ruizurraca.healthmanager.core.database.entity.HeartRateBucketEntity
import com.ruizurraca.healthmanager.core.database.entity.SourcePriorityEntity
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * After retention, a day's detail is gone and only buckets remain. The resolver must summarise from
 * those buckets, choosing **per bucket** the best-priority origin — not the best origin overall.
 *
 * The distinction is the whole rule: with one origin preferred globally, a bucket it did not record
 * would be filled from the second origin, inventing a reading for a bucket the preferred device has
 * no data for. Missing stays missing.
 */
@RunWith(RobolectricTestRunner::class)
class HistoricalBucketSummaryTest {
    private val day = LocalDate.of(2026, 6, 1)
    private val clock = Clock.fixed(Instant.parse("2026-12-16T20:00:00Z"), ZoneOffset.UTC)

    private fun db(): HealthDatabase =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    private fun resolver(db: HealthDatabase) =
        HeartRateDayResolver(
            heartRateDao = db.heartRateDao(),
            restingHeartRateDao = db.restingHeartRateDao(),
            sourcePriorityDao = db.sourcePriorityDao(),
            transactionRunner = RoomTransactionRunner(db),
            clock = clock,
        )

    private fun bucket(
        origin: String,
        start: Long,
        min: Int,
        max: Int,
        sum: Long,
        count: Int,
    ) = HeartRateBucketEntity(
        originPackage = origin,
        bucketStartEpochMs = start,
        localDate = day,
        minBpm = min,
        bpmSum = sum,
        avgBpm = ((2 * sum + count) / (2L * count)).toInt(),
        maxBpm = max,
        samplesCount = count,
    )

    private suspend fun priority(
        db: HealthDatabase,
        origin: String,
        rank: Int,
    ) = db.sourcePriorityDao().upsert(
        listOf(
            SourcePriorityEntity(
                dataType = HealthDataType.HEART_RATE.name,
                originPackage = origin,
                rank = rank,
            ),
        ),
    )

    private suspend fun summary(db: HealthDatabase) =
        db
            .heartRateDao()
            .observeDaily(day, day)
            .first()
            .firstOrNull()

    /** 10:00 UTC on the day, and the next bucket an hour later. */
    private val bucketA = 1_780_000_000_000L - Math.floorMod(1_780_000_000_000L, 300_000L)
    private val bucketB = bucketA + 300_000L

    @Test
    fun `given buckets from two origins then each bucket picks its own best origin`() =
        runTest {
            val db = db()
            priority(db, "com.watch", 0)
            priority(db, "com.phone", 1)
            // The watch has bucket A, the phone has both. Per-bucket winners: watch A, phone B.
            db.heartRateRetentionDao().insertBuckets(
                listOf(
                    bucket("com.watch", bucketA, 60, 60, 60, 1),
                    bucket("com.phone", bucketA, 100, 100, 100, 1),
                    bucket("com.phone", bucketB, 80, 80, 80, 1),
                ),
            )

            resolver(db).resolve(setOf(day))

            val row = summary(db)
            // Watch's 60 for A plus phone's 80 for B: never 100 (the loser in A) and never a sum of both.
            assertEquals(2, row?.samplesCount)
            assertEquals(60, row?.minBpm)
            assertEquals(80, row?.maxBpm)
            assertEquals(70, row?.avgBpm)
            db.close()
        }

    @Test
    fun `given a missing preferred-origin bucket then it is not backfilled`() =
        runTest {
            val db = db()
            priority(db, "com.watch", 0)
            priority(db, "com.phone", 1)
            // Only the phone recorded bucket A; the watch recorded nothing at all.
            db.heartRateRetentionDao().insertBuckets(listOf(bucket("com.phone", bucketA, 90, 90, 90, 1)))

            resolver(db).resolve(setOf(day))

            // The phone is the only origin present for that bucket, so it wins it. What must not happen
            // is inventing a watch reading for a bucket the watch never recorded.
            assertEquals(1, summary(db)?.samplesCount)
            assertEquals(90, summary(db)?.avgBpm)
            db.close()
        }

    @Test
    fun `given equal ranks then the origin name breaks the tie deterministically`() =
        runTest {
            val db = db()
            priority(db, "com.b", 0)
            priority(db, "com.a", 0)
            db.heartRateRetentionDao().insertBuckets(
                listOf(
                    bucket("com.b", bucketA, 70, 70, 70, 1),
                    bucket("com.a", bucketA, 60, 60, 60, 1),
                ),
            )

            resolver(db).resolve(setOf(day))

            // `com.a` sorts first, so it wins. Two runs must not disagree.
            assertEquals(60, summary(db)?.avgBpm)
            db.close()
        }

    @Test
    fun `given buckets on an old day then the summary comes from them, not from nothing`() =
        runTest {
            val db = db()
            // No detail rows at all: retention already ran. Without bucket support this day's row
            // would be deleted, losing the only record the user has of it.
            db.heartRateRetentionDao().insertBuckets(listOf(bucket("com.watch", bucketA, 55, 65, 120, 2)))

            resolver(db).resolve(setOf(day))

            val row = summary(db)
            assertEquals(2, row?.samplesCount)
            assertEquals(55, row?.minBpm)
            assertEquals(65, row?.maxBpm)
            assertEquals(60, row?.avgBpm)
            db.close()
        }
}
