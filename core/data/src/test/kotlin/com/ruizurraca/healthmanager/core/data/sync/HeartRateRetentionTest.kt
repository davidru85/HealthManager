package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateRetention
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.RoomTransactionRunner
import com.ruizurraca.healthmanager.core.database.entity.HeartRateSampleEntity
import com.ruizurraca.healthmanager.core.database.entity.HeartRateSeriesEntity
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Detail older than the window becomes buckets; exactly at the cutoff it stays detail. */
@RunWith(RobolectricTestRunner::class)
class HeartRateRetentionTest {
    private val now = Instant.parse("2026-12-15T12:00:00Z")
    private val old = LocalDate.of(2026, 10, 1)

    private fun db(): HealthDatabase =
        androidx.room3.Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
            .allowMainThreadQueries()
            .build()

    private suspend fun series(
        db: HealthDatabase,
        origin: String = "com.watch",
    ) {
        db.heartRateDao().upsertSeries(
            listOf(
                HeartRateSeriesEntity(
                    hcId = "s1",
                    startEpochMs = 0,
                    startOffsetSeconds = 0,
                    endEpochMs = 1,
                    endOffsetSeconds = 0,
                    originPackage = origin,
                    lastModifiedEpochMs = 1,
                    localDateStart = old,
                    localDateEnd = old,
                ),
            ),
        )
    }

    private suspend fun sample(
        db: HealthDatabase,
        at: Instant,
        bpm: Int,
        duplicate: Boolean = false,
    ) {
        db.heartRateDao().upsertSamples(
            listOf(
                HeartRateSampleEntity(
                    seriesHcId = "s1",
                    timeEpochMs = at.toEpochMilli(),
                    localDate = old,
                    bpm = bpm,
                    isDuplicate = duplicate,
                ),
            ),
        )
    }

    private fun retention(
        db: HealthDatabase,
        at: Instant = now,
        zone: java.time.ZoneId = ZoneOffset.UTC,
    ) = HeartRateRetention(
        heartRateDao = db.heartRateRetentionDao(),
        transactionRunner = RoomTransactionRunner(db),
        clock = Clock.fixed(at, ZoneOffset.UTC),
        zone = { zone },
    )

    @Test
    fun `given old non-duplicate samples then they become one bucket and the detail is gone`() =
        runTest {
            val db = db()
            series(db)
            val base = Instant.parse("2026-10-01T10:00:00Z")
            sample(db, base, 60)
            sample(db, base.plusSeconds(1), 62)
            sample(db, base.plusSeconds(2), 64)

            retention(db).run()

            val buckets = db.heartRateRetentionDao().bucketsOn(old)
            assertThat(buckets.size).isEqualTo(1)
            assertThat(buckets.single().bpmSum).isEqualTo(186)
            assertThat(buckets.single().samplesCount).isEqualTo(3)
            assertThat(db.heartRateDao().countSamples()).isEqualTo(0)
            db.close()
        }

    @Test
    fun `given a sample exactly at the cutoff then it stays detail`() =
        runTest {
            val db = db()
            series(db)
            val cutoff = now.minus(Duration.ofDays(30))
            db.heartRateDao().upsertSamples(
                listOf(
                    HeartRateSampleEntity(
                        seriesHcId = "s1",
                        timeEpochMs = cutoff.toEpochMilli(),
                        localDate = cutoff.atZone(ZoneOffset.UTC).toLocalDate(),
                        bpm = 70,
                        isDuplicate = false,
                    ),
                ),
            )

            retention(db).run()

            assertThat(db.heartRateDao().countSamples()).isEqualTo(1)
            db.close()
        }

    @Test
    fun `given a sample on the cutoff day then the day is left alone until it is whole`() =
        runTest {
            val db = db()
            series(db)
            val cutoff = now.minus(Duration.ofDays(30))
            val cutoffDay = cutoff.atZone(ZoneOffset.UTC).toLocalDate()
            // Earlier in the same day as the cutoff: half of the day is still detail.
            db.heartRateDao().upsertSamples(
                listOf(
                    HeartRateSampleEntity(
                        seriesHcId = "s1",
                        timeEpochMs = cutoff.minusSeconds(3_600).toEpochMilli(),
                        localDate = cutoffDay,
                        bpm = 70,
                        isDuplicate = false,
                    ),
                ),
            )

            retention(db).run()

            // Condensing it would later leave a half-detail, half-bucket day.
            assertThat(db.heartRateDao().countSamples()).isEqualTo(1)
            db.close()
        }

    @Test
    fun `given a sample one millisecond older then it is condensed`() =
        runTest {
            val db = db()
            series(db)
            val cutoff = now.minus(Duration.ofDays(30))
            db.heartRateDao().upsertSamples(
                listOf(
                    HeartRateSampleEntity(
                        seriesHcId = "s1",
                        timeEpochMs = cutoff.toEpochMilli() - 1,
                        localDate = cutoff.atZone(ZoneOffset.UTC).toLocalDate().minusDays(1),
                        bpm = 70,
                        isDuplicate = false,
                    ),
                ),
            )

            retention(db).run()

            assertThat(db.heartRateDao().countSamples()).isEqualTo(0)
            db.close()
        }

    @Test
    fun `given duplicates then they are deleted and never bucketed`() =
        runTest {
            val db = db()
            series(db)
            val base = Instant.parse("2026-10-01T10:00:00Z")
            sample(db, base, 60)
            sample(db, base.plusSeconds(1), 200, duplicate = true)

            retention(db).run()

            val buckets = db.heartRateRetentionDao().bucketsOn(old)
            // The 200 was a duplicate: it must not raise the max.
            assertThat(buckets.single().maxBpm).isEqualTo(60)
            assertThat(buckets.single().samplesCount).isEqualTo(1)
            db.close()
        }

    @Test
    fun `given a rerun then the bucket is unchanged`() =
        runTest {
            val db = db()
            series(db)
            val base = Instant.parse("2026-10-01T10:00:00Z")
            sample(db, base, 60)
            sample(db, base.plusSeconds(1), 62)
            retention(db).run()
            val first = db.heartRateRetentionDao().bucketsOn(old).single()

            retention(db).run()

            assertThat(db.heartRateRetentionDao().bucketsOn(old).single()).isEqualTo(first)
            db.close()
        }

    @Test
    fun `given newer samples and the daily row then they are untouched`() =
        runTest {
            val db = db()
            series(db)
            val fresh = now.minus(Duration.ofDays(1))
            val freshDate = fresh.atZone(ZoneOffset.UTC).toLocalDate()
            db.heartRateDao().upsertSamples(
                listOf(
                    HeartRateSampleEntity(
                        seriesHcId = "s1",
                        timeEpochMs = fresh.toEpochMilli(),
                        localDate = freshDate,
                        bpm = 80,
                        isDuplicate = false,
                    ),
                ),
            )
            db.heartRateDao().upsertDaily(
                listOf(
                    com.ruizurraca.healthmanager.core.database.entity.DailyHeartRateEntity(
                        localDate = freshDate,
                        minBpm = 80,
                        avgBpm = 80,
                        maxBpm = 80,
                        restingBpm = null,
                        samplesCount = 1,
                        computedAtEpochMs = 0,
                    ),
                ),
            )

            retention(db).run()

            assertThat(db.heartRateDao().countSamples()).isEqualTo(1)
            assertThat(db.heartRateDao().dailySnapshot(listOf(freshDate)).size).isEqualTo(1)
            db.close()
        }

    @Test
    fun `given America Los_Angeles when the cutoff falls mid-day then that day is not condensed`() =
        runTest {
            // 2026-12-15T02:00Z is 18:00 on 2026-12-14 in Los Angeles, so the cutoff splits that local
            // day; condensing it in UTC left the day at 120/120/120 until the next retention pass.
            val db = db()
            series(db)
            val day = LocalDate.of(2026, 11, 14)
            val base = Instant.parse("2026-11-14T19:00:00Z")
            listOf(60, 90, 120).forEachIndexed { index, bpm ->
                db.heartRateDao().upsertSamples(
                    listOf(
                        HeartRateSampleEntity(
                            seriesHcId = "s1",
                            timeEpochMs = base.plusSeconds(index * 60L).toEpochMilli(),
                            localDate = day,
                            bpm = bpm,
                            isDuplicate = false,
                        ),
                    ),
                )
            }

            retention(db, at = Instant.parse("2026-12-15T02:00:00Z"), zone = java.time.ZoneId.of("America/Los_Angeles"))
                .run()

            assertThat(db.heartRateRetentionDao().bucketsOn(day).size).isEqualTo(0)
            assertThat(db.heartRateDao().countSamples()).isEqualTo(3)

            retention(db, at = Instant.parse("2026-12-16T02:00:00Z"), zone = java.time.ZoneId.of("America/Los_Angeles"))
                .run()

            assertThat(db.heartRateRetentionDao().bucketsOn(day).size).isEqualTo(1)
            assertThat(
                db
                    .heartRateRetentionDao()
                    .bucketsOn(day)
                    .single()
                    .samplesCount,
            ).isEqualTo(3)
            db.close()
        }
}
