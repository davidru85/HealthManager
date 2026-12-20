package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.data.sync.steps.StepsDayWriter
import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.database.entity.DailyStepsEntity
import com.ruizurraca.healthmanager.core.database.entity.DirtyDayEntity
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDailyAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDurationAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcMetric
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** The writer is the only path from an aggregate to `daily_steps`; both branches must be covered. */
@RunWith(RobolectricTestRunner::class)
class StepsDayWriterTest {
    private class Source(
        private val rows: List<HcDailyAggregate>,
    ) : com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource by FailingSource() {
        override suspend fun aggregateDaily(
            type: HealthDataType,
            days: ClosedRange<LocalDate>,
            recordClasses: Set<HcRecordClass>,
        ): List<HcDailyAggregate> = rows.filter { it.date in days }

        /** The daily writer now also drains the day's hours; this fake stores none. */
        override suspend fun aggregateHourly(
            type: HealthDataType,
            start: java.time.LocalDateTime,
            endExclusive: java.time.LocalDateTime,
            recordClasses: Set<HcRecordClass>,
        ): List<HcDurationAggregate> = emptyList()
    }

    private fun database() =
        androidx.room3.Room
            .inMemoryDatabaseBuilder<com.ruizurraca.healthmanager.core.database.HealthDatabase>()
            .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
            .allowMainThreadQueries()
            .build()

    private val runner =
        object : TransactionRunner {
            override suspend fun <T> run(block: suspend () -> T): T = block()
        }

    @Test
    fun `given an aggregate then the daily total is stored`() =
        runTest {
            val db = database()
            val day = LocalDate.of(2026, 12, 14)
            val writer =
                StepsDayWriter(
                    DailyAggregator(Source(listOf(HcDailyAggregate(day, mapOf(HcMetric.STEPS_COUNT to 1234.0))))),
                    runner,
                    db,
                    Clock.fixed(Instant.parse("2026-12-15T00:00:00Z"), ZoneOffset.UTC),
                    HourlyDayWriter(
                        Source(emptyList()),
                        runner,
                        db,
                        Clock.fixed(Instant.parse("2026-12-15T00:00:00Z"), ZoneOffset.UTC),
                    ),
                )

            writer.drain(listOf(day))

            assertThat(db.stepsDao().countDaily(day, day)).isEqualTo(1)
            db.close()
        }

    @Test
    fun `given a day whose records are gone then its stored total is removed`() =
        runTest {
            val db = database()
            val day = LocalDate.of(2026, 12, 14)
            db.stepsDao().upsertDaily(listOf(DailyStepsEntity(day, 999, 0)))
            val writer =
                StepsDayWriter(
                    DailyAggregator(Source(emptyList())),
                    runner,
                    db,
                    Clock.fixed(Instant.parse("2026-12-15T00:00:00Z"), ZoneOffset.UTC),
                    HourlyDayWriter(
                        Source(emptyList()),
                        runner,
                        db,
                        Clock.fixed(Instant.parse("2026-12-15T00:00:00Z"), ZoneOffset.UTC),
                    ),
                )

            writer.drain(listOf(day))

            assertThat(db.stepsDao().countDaily(day, day)).isEqualTo(0)
            db.close()
        }

    @Test
    fun `given an aggregate without STEPS_COUNT then no row is written`() =
        runTest {
            val db = database()
            val day = LocalDate.of(2026, 12, 14)
            db.stepsDao().upsertDaily(listOf(DailyStepsEntity(day, 999, 0)))
            val writer =
                StepsDayWriter(
                    // The aggregate came back for the day but without the metric we read.
                    DailyAggregator(Source(listOf(HcDailyAggregate(day, mapOf(HcMetric.ENERGY_TOTAL_KCAL to 1.0))))),
                    runner,
                    db,
                    Clock.fixed(Instant.parse("2026-12-15T00:00:00Z"), ZoneOffset.UTC),
                    HourlyDayWriter(
                        Source(emptyList()),
                        runner,
                        db,
                        Clock.fixed(Instant.parse("2026-12-15T00:00:00Z"), ZoneOffset.UTC),
                    ),
                )

            writer.drain(listOf(day))

            // Storing 0 here is exactly what the definition forbids: no data is not zero steps.
            assertThat(db.stepsDao().countDaily(day, day)).isEqualTo(0)
            db.close()
        }
}
