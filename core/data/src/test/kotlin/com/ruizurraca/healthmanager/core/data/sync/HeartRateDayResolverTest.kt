package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateDayResolver
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.RoomTransactionRunner
import com.ruizurraca.healthmanager.core.database.entity.HeartRateSampleEntity
import com.ruizurraca.healthmanager.core.database.entity.HeartRateSeriesEntity
import com.ruizurraca.healthmanager.core.database.entity.SourcePriorityEntity
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Per-minute dedup, then a summary from the survivors: the summary must never count duplicates. */
@RunWith(RobolectricTestRunner::class)
class HeartRateDayResolverTest {
    private val day = LocalDate.of(2026, 12, 14)
    private val base = Instant.parse("2026-12-14T10:00:00Z")

    private fun db(): HealthDatabase =
        androidx.room3.Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
            .allowMainThreadQueries()
            .build()

    private fun resolver(db: HealthDatabase) =
        HeartRateDayResolver(
            db.heartRateDao(),
            db.restingHeartRateDao(),
            db.sourcePriorityDao(),
            RoomTransactionRunner(db),
            Clock.fixed(Instant.parse("2026-12-15T00:00:00Z"), ZoneOffset.UTC),
        )

    private suspend fun series(
        db: HealthDatabase,
        id: String,
        origin: String,
        samples: List<Pair<Instant, Int>>,
    ) {
        db.heartRateDao().upsertSeries(
            listOf(
                HeartRateSeriesEntity(
                    hcId = id,
                    startEpochMs = base.toEpochMilli(),
                    startOffsetSeconds = 0,
                    endEpochMs = base.plusSeconds(3600).toEpochMilli(),
                    endOffsetSeconds = 0,
                    originPackage = origin,
                    lastModifiedEpochMs = 1_000L,
                    localDateStart = day,
                    localDateEnd = day,
                ),
            ),
        )
        db.heartRateDao().upsertSamples(
            samples.map {
                HeartRateSampleEntity(
                    seriesHcId = id,
                    timeEpochMs = it.first.toEpochMilli(),
                    localDate = day,
                    bpm = it.second,
                    isDuplicate = false,
                )
            },
        )
    }

    @Test
    fun `given one origin then every sample counts in the summary`() =
        runTest {
            val db = db()
            db.sourcePriorityDao().upsert(listOf(SourcePriorityEntity(HealthDataType.HEART_RATE.name, "com.watch", 0)))
            series(db, "s1", "com.watch", listOf(base to 60, base.plusSeconds(60) to 80))

            resolver(db).resolve(setOf(day))

            val row = db.heartRateDao().dailySnapshot(listOf(day)).single()
            assertThat(row.minBpm).isEqualTo(60)
            assertThat(row.maxBpm).isEqualTo(80)
            assertThat(row.avgBpm).isEqualTo(70)
            assertThat(row.samplesCount).isEqualTo(2)
            db.close()
        }

    @Test
    fun `given a second origin in the same minute then its sample is excluded from the summary`() =
        runTest {
            val db = db()
            db.sourcePriorityDao().upsert(
                listOf(
                    SourcePriorityEntity(HealthDataType.HEART_RATE.name, "com.watch", 0),
                    SourcePriorityEntity(HealthDataType.HEART_RATE.name, "com.phone", 1),
                ),
            )
            series(db, "s1", "com.watch", listOf(base to 60))
            series(db, "s2", "com.phone", listOf(base.plusSeconds(5) to 200))

            resolver(db).resolve(setOf(day))

            val row = db.heartRateDao().dailySnapshot(listOf(day)).single()
            // The phone's 200 must not reach the max: it is a duplicate of the same minute.
            assertThat(row.maxBpm).isEqualTo(60)
            assertThat(row.samplesCount).isEqualTo(1)
            db.close()
        }

    @Test
    fun `given a day whose samples are all duplicates then no summary is stored`() =
        runTest {
            val db = db()
            db.sourcePriorityDao().upsert(listOf(SourcePriorityEntity(HealthDataType.HEART_RATE.name, "com.watch", 0)))
            series(db, "s1", "com.watch", listOf(base to 60))
            resolver(db).resolve(setOf(day))

            // Ask again for a day that has no samples at all: the stale row must go, not stay as zero.
            resolver(db).resolve(setOf(day.plusDays(5)))

            assertThat(db.heartRateDao().dailySnapshot(listOf(day.plusDays(5))).size).isEqualTo(0)
            db.close()
        }

    @Test
    fun `given a day with no samples then the stored row is removed`() =
        runTest {
            val db = db()
            db.sourcePriorityDao().upsert(listOf(SourcePriorityEntity(HealthDataType.HEART_RATE.name, "com.watch", 0)))
            db.heartRateDao().upsertDaily(
                listOf(
                    com.ruizurraca.healthmanager.core.database.entity.DailyHeartRateEntity(
                        localDate = day,
                        minBpm = 60,
                        avgBpm = 60,
                        maxBpm = 60,
                        restingBpm = null,
                        samplesCount = 1,
                        computedAtEpochMs = 0,
                    ),
                ),
            )

            resolver(db).resolve(setOf(day))

            assertThat(db.heartRateDao().dailySnapshot(listOf(day))).isEqualTo(emptyList())
            db.close()
        }
}
