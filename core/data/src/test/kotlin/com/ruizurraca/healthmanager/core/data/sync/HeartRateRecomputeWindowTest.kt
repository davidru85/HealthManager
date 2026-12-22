package com.ruizurraca.healthmanager.core.data.sync

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.data.repository.DuplicateResolvers
import com.ruizurraca.healthmanager.core.data.repository.SourcePriorityRecomputer
import com.ruizurraca.healthmanager.core.data.sync.exercise.ExerciseDuplicateResolver
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateDayResolver
import com.ruizurraca.healthmanager.core.data.sync.sleep.SleepDuplicateResolver
import com.ruizurraca.healthmanager.core.data.sync.weight.WeightDuplicateResolver
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.RoomTransactionRunner
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.access.DatabaseOpener
import com.ruizurraca.healthmanager.core.database.access.LazyDatabaseAccess
import com.ruizurraca.healthmanager.core.database.entity.HeartRateSampleEntity
import com.ruizurraca.healthmanager.core.database.entity.HeartRateSeriesEntity
import com.ruizurraca.healthmanager.core.database.entity.SourcePriorityEntity
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncReport
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.assertEquals

/**
 * A source reorder recomputes only the last 30 days (ADR-011, SYNC_ENGINE step 71). The recomputer
 * used to walk every stored day, so a reorder over a year of buckets rewrote the whole history.
 */
@RunWith(RobolectricTestRunner::class)
class HeartRateRecomputeWindowTest {
    private val now = Instant.parse("2026-12-14T12:00:00Z")

    private fun database(): HealthDatabase =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    private fun access(db: HealthDatabase): DatabaseAccess = LazyDatabaseAccess(DatabaseOpener { db })

    private suspend fun storedDay(
        db: HealthDatabase,
        day: LocalDate,
        origin: String,
    ) {
        val base = day.atStartOfDay(ZoneOffset.UTC).toInstant().plusSeconds(3_600)
        db.heartRateDao().upsertSeries(
            listOf(
                HeartRateSeriesEntity(
                    hcId = "series-$day",
                    startEpochMs = base.toEpochMilli(),
                    startOffsetSeconds = 0,
                    endEpochMs = base.plusSeconds(600).toEpochMilli(),
                    endOffsetSeconds = 0,
                    originPackage = origin,
                    lastModifiedEpochMs = 1_000,
                    localDateStart = day,
                    localDateEnd = day,
                ),
            ),
        )
        db.heartRateDao().upsertSamples(
            listOf(
                HeartRateSampleEntity(
                    seriesHcId = "series-$day",
                    timeEpochMs = base.toEpochMilli(),
                    localDate = day,
                    bpm = 60,
                ),
            ),
        )
    }

    private fun recomputer(db: HealthDatabase): SourcePriorityRecomputer {
        val clock = Clock.fixed(now, ZoneOffset.UTC)
        val runner = RoomTransactionRunner(db)
        return SourcePriorityRecomputer(
            coordinator =
                SyncCoordinator(
                    runner = { _, _ -> SyncReport(SyncTrigger.MANUAL, now, now, emptyMap()) },
                    clock = clock,
                    throttleWindow = java.time.Duration.ofMinutes(5),
                    lastRunAtEpochMs = { null },
                ),
            databaseAccess = access(db),
            resolvers =
                DuplicateResolvers(
                    weight = WeightDuplicateResolver(db.weightDao(), db.sourcePriorityDao(), runner),
                    exercise = ExerciseDuplicateResolver(db.exerciseDao(), db.sourcePriorityDao(), runner),
                    sleep = SleepDuplicateResolver(db.sleepDao(), db.sourcePriorityDao(), runner),
                    heartRate =
                        HeartRateDayResolver(
                            heartRateDao = db.heartRateDao(),
                            restingHeartRateDao = db.restingHeartRateDao(),
                            sourcePriorityDao = db.sourcePriorityDao(),
                            transactionRunner = RoomTransactionRunner(db),
                            clock = clock,
                        ),
                ),
            clock = clock,
            zone = { ZoneOffset.UTC },
        )
    }

    @Test
    fun `given days older than 30 then a reorder does not touch their summaries`() =
        runTest {
            val db = database()
            val recent = LocalDate.of(2026, 12, 10)
            val old = LocalDate.of(2026, 6, 1)
            db.sourcePriorityDao().upsert(
                listOf(
                    SourcePriorityEntity(HealthDataType.HEART_RATE.name, "com.watch", 0),
                    SourcePriorityEntity(HealthDataType.HEART_RATE.name, "com.phone", 1),
                ),
            )
            storedDay(db, recent, "com.watch")
            // The old day does have a sample, so it is a candidate for recomputation. Its stored
            // summary carries values that a recompute would overwrite with the sample's own (60/60/60,
            // count 1); if they survive, the recompute never reached that day.
            storedDay(db, old, "com.watch")
            db.heartRateDao().upsertDaily(
                listOf(
                    com.ruizurraca.healthmanager.core.database.entity.DailyHeartRateEntity(
                        localDate = old,
                        minBpm = 41,
                        avgBpm = 42,
                        maxBpm = 43,
                        restingBpm = null,
                        samplesCount = 7,
                        computedAtEpochMs = 1_000,
                    ),
                ),
            )

            recomputer(db).recompute(HealthDataType.HEART_RATE)

            val after = db.heartRateDao().dailySnapshot(listOf(old)).single()
            assertEquals(1_000, after.computedAtEpochMs)
            assertEquals(42, after.avgBpm)
            assertEquals(7, after.samplesCount)
            db.close()
        }
}
