package com.ruizurraca.healthmanager.core.data.sync.heartrate

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.HealthDatabase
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
 * The resolver end to end: a day's samples become one summary, and two origins in the same minute
 * contribute **one** reading, not two. Without the dedup the mean would be dragged toward whichever
 * device happened to sample more often — a phone in a pocket and a watch on a wrist disagree.
 */
@RunWith(RobolectricTestRunner::class)
class HeartRateDayResolverTest {
    private val day = LocalDate.of(2026, 12, 16)
    private val clock = Clock.fixed(Instant.parse("2026-12-16T20:00:00Z"), ZoneOffset.UTC)

    private fun database(): HealthDatabase =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    private fun resolver(db: HealthDatabase) =
        HeartRateDayResolver(
            heartRateDao = db.heartRateDao(),
            restingHeartRateDao = db.restingHeartRateDao(),
            sourcePriorityDao = db.sourcePriorityDao(),
            transactionRunner =
                com.ruizurraca.healthmanager.core.database
                    .RoomTransactionRunner(db),
            clock = clock,
        )

    private suspend fun sample(
        db: HealthDatabase,
        seriesId: String,
        at: Instant,
        bpm: Int,
    ) = db.heartRateDao().upsertSamples(
        listOf(
            com.ruizurraca.healthmanager.core.database.entity.HeartRateSampleEntity(
                seriesHcId = seriesId,
                timeEpochMs = at.toEpochMilli(),
                localDate = day,
                bpm = bpm,
            ),
        ),
    )

    private suspend fun summary(db: HealthDatabase) =
        db
            .heartRateDao()
            .observeDaily(day, day)
            .first()
            .firstOrNull()

    @Test
    fun `given two origins in one minute then the summary counts the preferred one only`() =
        runTest {
            val db = database()
            // Watch ranks above phone; both report the same minute with different values.
            db.sourcePriorityDao().upsert(
                listOf(
                    com.ruizurraca.healthmanager.core.database.entity.SourcePriorityEntity(
                        dataType = com.ruizurraca.healthmanager.core.model.HealthDataType.HEART_RATE.name,
                        originPackage = "com.watch",
                        rank = 0,
                    ),
                    com.ruizurraca.healthmanager.core.database.entity.SourcePriorityEntity(
                        dataType = com.ruizurraca.healthmanager.core.model.HealthDataType.HEART_RATE.name,
                        originPackage = "com.phone",
                        rank = 1,
                    ),
                ),
            )
            val minute = Instant.parse("2026-12-16T10:00:10Z")
            db.heartRateDao().upsertSeries(
                listOf(
                    com.ruizurraca.healthmanager.core.database.entity.HeartRateSeriesEntity(
                        hcId = "w1",
                        startEpochMs = minute.toEpochMilli(),
                        startOffsetSeconds = 0,
                        endEpochMs = minute.toEpochMilli(),
                        endOffsetSeconds = 0,
                        originPackage = "com.watch",
                        lastModifiedEpochMs = minute.toEpochMilli(),
                        localDateStart = day,
                        localDateEnd = day,
                    ),
                    com.ruizurraca.healthmanager.core.database.entity.HeartRateSeriesEntity(
                        hcId = "p1",
                        startEpochMs = minute.toEpochMilli(),
                        startOffsetSeconds = 0,
                        endEpochMs = minute.toEpochMilli(),
                        endOffsetSeconds = 0,
                        originPackage = "com.phone",
                        lastModifiedEpochMs = minute.toEpochMilli(),
                        localDateStart = day,
                        localDateEnd = day,
                    ),
                ),
            )
            sample(db, "w1", minute, bpm = 60)
            sample(db, "p1", minute.plusSeconds(15), bpm = 100)

            resolver(db).resolve(setOf(day))

            val row = summary(db)
            // One reading survives: the phone's 100 never enters min, max or the mean.
            assertEquals(1, row?.samplesCount)
            assertEquals(60, row?.minBpm)
            assertEquals(60, row?.maxBpm)
            assertEquals(60, row?.avgBpm)
        }

    @Test
    fun `given samples in different minutes then every one counts`() =
        runTest {
            val db = database()
            db.heartRateDao().upsertSeries(
                listOf(
                    com.ruizurraca.healthmanager.core.database.entity.HeartRateSeriesEntity(
                        hcId = "w1",
                        startEpochMs = Instant.parse("2026-12-16T10:00:00Z").toEpochMilli(),
                        startOffsetSeconds = 0,
                        endEpochMs = Instant.parse("2026-12-16T10:02:00Z").toEpochMilli(),
                        endOffsetSeconds = 0,
                        originPackage = "com.watch",
                        lastModifiedEpochMs = 0,
                        localDateStart = day,
                        localDateEnd = day,
                    ),
                ),
            )
            sample(db, "w1", Instant.parse("2026-12-16T10:00:10Z"), 60)
            sample(db, "w1", Instant.parse("2026-12-16T10:01:10Z"), 70)

            resolver(db).resolve(setOf(day))

            val row = summary(db)
            assertEquals(2, row?.samplesCount)
            assertEquals(60, row?.minBpm)
            assertEquals(70, row?.maxBpm)
            assertEquals(65, row?.avgBpm)
        }

    @Test
    fun `given a day with no samples then its summary row is removed, not zeroed`() =
        runTest {
            val db = database()

            resolver(db).resolve(setOf(day))

            // "No data" and "a pulse of zero" are different claims; a zeroed row would be the latter.
            assertEquals(null, summary(db))
        }
}
