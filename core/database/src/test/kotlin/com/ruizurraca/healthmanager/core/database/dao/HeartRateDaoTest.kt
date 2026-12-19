package com.ruizurraca.healthmanager.core.database.dao

import com.ruizurraca.healthmanager.core.database.TestDb
import com.ruizurraca.healthmanager.core.database.entity.HeartRateBucketEntity
import com.ruizurraca.healthmanager.core.database.entity.HeartRateSampleEntity
import com.ruizurraca.healthmanager.core.database.entity.HeartRateSeriesEntity
import kotlinx.coroutines.test.runTest
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class HeartRateDaoTest : TestDb() {
    private val day = LocalDate.of(2026, 12, 15)

    private fun series(id: String) =
        HeartRateSeriesEntity(
            hcId = id,
            startEpochMs = 1_000,
            startOffsetSeconds = 0,
            endEpochMs = 2_000,
            endOffsetSeconds = 0,
            originPackage = "com.test.watch",
            lastModifiedEpochMs = 5,
            localDateStart = day,
            localDateEnd = day,
        )

    private fun sample(
        seriesId: String,
        time: Long,
        bpm: Int = 60,
        duplicate: Boolean = false,
    ) = HeartRateSampleEntity(seriesId, time, day, bpm, duplicate)

    @Test
    fun `given samples replaced then only the new block remains`() =
        runTest {
            val db = openDatabase()
            db.heartRateDao().upsertSeries(listOf(series("s")))
            db.heartRateDao().upsertSamples(listOf(sample("s", 1_000)))

            db.heartRateDao().deleteSamples("s")
            db.heartRateDao().upsertSamples(listOf(sample("s", 2_000), sample("s", 3_000)))

            assertEquals(2, db.heartRateDao().countSamples())
            db.close()
        }

    @Test
    fun `given duplicate flags then only non duplicates are read for a date`() =
        runTest {
            val db = openDatabase()
            db.heartRateDao().upsertSeries(listOf(series("s")))
            db.heartRateDao().upsertSamples(listOf(sample("s", 1_000), sample("s", 2_000, duplicate = true)))

            val samples = db.heartRateDao().samplesForDates(listOf(day))

            assertEquals(1, samples.size)
            db.close()
        }

    @Test
    fun `given a flag set then clearing restores the samples`() =
        runTest {
            val db = openDatabase()
            db.heartRateDao().upsertSeries(listOf(series("s")))
            db.heartRateDao().upsertSamples(listOf(sample("s", 1_000), sample("s", 2_000)))
            db.heartRateDao().markDuplicateSamples("s", listOf(2_000))

            db.heartRateDao().clearDuplicateFlags(listOf(day))

            assertEquals(2, db.heartRateDao().samplesForDates(listOf(day)).size)
            db.close()
        }

    @Test
    fun `given old samples then retention deletes only those before the cut`() =
        runTest {
            val db = openDatabase()
            db.heartRateDao().upsertSeries(listOf(series("s")))
            db.heartRateDao().upsertSamples(listOf(sample("s", 1_000), sample("s", 5_000)))

            db.heartRateRetentionDao().deleteSamplesOlderThan(4_000)

            assertEquals(1, db.heartRateDao().countSamples())
            db.close()
        }

    @Test
    fun `given a series deleted then its samples cascade away`() =
        runTest {
            val db = openDatabase()
            db.heartRateDao().upsertSeries(listOf(series("s")))
            db.heartRateDao().upsertSamples(listOf(sample("s", 1_000)))

            db.heartRateDao().upsertSeries(listOf(series("other")))
            db.heartRateDao().deleteSamples("s")

            assertEquals(0, db.heartRateDao().countSamples())
            db.close()
        }

    @Test
    fun `given buckets per origin then each origin keeps its own bucket`() =
        runTest {
            val db = openDatabase()
            db.heartRateRetentionDao().insertBuckets(
                listOf(
                    HeartRateBucketEntity("watch", 1_000, day, 50, 300, 60, 70, 5),
                    HeartRateBucketEntity("phone", 1_000, day, 55, 310, 62, 72, 5),
                ),
            )

            assertEquals(2, db.heartRateRetentionDao().countBuckets())
            db.close()
        }

    @Test
    fun `given an older bucket date then only those before the cut are selected`() =
        runTest {
            val db = openDatabase()
            val older = day.minusDays(40)
            db.heartRateRetentionDao().insertBuckets(
                listOf(
                    HeartRateBucketEntity("watch", 1_000, older, 50, 300, 60, 70, 5),
                    HeartRateBucketEntity("watch", 2_000, day, 50, 300, 60, 70, 5),
                ),
            )

            val old = db.heartRateRetentionDao().bucketsOlderThan(day.minusDays(30))

            assertEquals(listOf(older), old.map { it.localDate })
            db.close()
        }
}
