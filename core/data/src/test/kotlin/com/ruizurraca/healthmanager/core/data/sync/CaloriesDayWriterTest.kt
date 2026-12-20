package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.ruizurraca.healthmanager.core.data.sync.calories.CaloriesDayWriter
import com.ruizurraca.healthmanager.core.data.sync.calories.CaloriesSyncer
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.database.entity.DailyCaloriesEntity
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

/** The writer is the only path from an aggregate to `daily_calories`; the optional active rule lives here. */
@RunWith(RobolectricTestRunner::class)
class CaloriesDayWriterTest {
    private val day = LocalDate.of(2026, 12, 14)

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

    private val runner =
        object : TransactionRunner {
            override suspend fun <T> run(block: suspend () -> T): T = block()
        }

    private fun db() =
        androidx.room3.Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
            .allowMainThreadQueries()
            .build()

    private fun clock() = Clock.fixed(Instant.parse("2026-12-15T00:00:00Z"), ZoneOffset.UTC)

    @Test
    fun `given a total aggregate then the day is stored`() =
        runTest {
            val database = db()
            val writer =
                CaloriesDayWriter(
                    DailyAggregator(Source(listOf(HcDailyAggregate(day, mapOf(HcMetric.ENERGY_TOTAL_KCAL to 500.0))))),
                    runner,
                    database,
                    clock(),
                    { setOf(CaloriesSyncer.PERMISSION_READ_TOTAL) },
                    HourlyDayWriter(Source(emptyList()), runner, database, clock()),
                )

            writer.drain(listOf(day))

            val stored = database.caloriesDao().observeDailySnapshot(listOf(day)).single()
            assertThat(stored.totalKcal).isEqualTo(500.0)
            assertThat(stored.activeKcal).isNull()
            database.close()
        }

    @Test
    fun `given total without active permission then the stored active value is preserved`() =
        runTest {
            val database = db()
            database.caloriesDao().upsertDaily(listOf(DailyCaloriesEntity(day, 400.0, 150.0, 0)))
            val writer =
                CaloriesDayWriter(
                    DailyAggregator(Source(listOf(HcDailyAggregate(day, mapOf(HcMetric.ENERGY_TOTAL_KCAL to 500.0))))),
                    runner,
                    database,
                    clock(),
                    { setOf(CaloriesSyncer.PERMISSION_READ_TOTAL) },
                    HourlyDayWriter(Source(emptyList()), runner, database, clock()),
                )

            writer.drain(listOf(day))

            val stored = database.caloriesDao().observeDailySnapshot(listOf(day)).single()
            assertThat(stored.totalKcal).isEqualTo(500.0)
            assertThat(stored.activeKcal).isEqualTo(150.0)
            database.close()
        }

    @Test
    fun `given active granted but no longer returned then active becomes null`() =
        runTest {
            val database = db()
            database.caloriesDao().upsertDaily(listOf(DailyCaloriesEntity(day, 400.0, 150.0, 0)))
            val writer =
                CaloriesDayWriter(
                    DailyAggregator(Source(listOf(HcDailyAggregate(day, mapOf(HcMetric.ENERGY_TOTAL_KCAL to 500.0))))),
                    runner,
                    database,
                    clock(),
                    { setOf(CaloriesSyncer.PERMISSION_READ_TOTAL, CaloriesSyncer.PERMISSION_READ_ACTIVE) },
                    HourlyDayWriter(Source(emptyList()), runner, database, clock()),
                )

            writer.drain(listOf(day))

            val stored = database.caloriesDao().observeDailySnapshot(listOf(day)).single()
            assertThat(stored.activeKcal).isNull()
            database.close()
        }

    @Test
    fun `given a day with no aggregate then its row is removed`() =
        runTest {
            val database = db()
            database.caloriesDao().upsertDaily(listOf(DailyCaloriesEntity(day, 400.0, 150.0, 0)))
            val writer =
                CaloriesDayWriter(
                    DailyAggregator(Source(emptyList())),
                    runner,
                    database,
                    clock(),
                    { setOf(CaloriesSyncer.PERMISSION_READ_TOTAL) },
                    HourlyDayWriter(Source(emptyList()), runner, database, clock()),
                )

            writer.drain(listOf(day))

            assertThat(database.caloriesDao().observeDailySnapshot(listOf(day)).size).isEqualTo(0)
            database.close()
        }

    @Test
    fun `given active only while granted then active is stored and total stays null`() =
        runTest {
            val database = db()
            val writer =
                CaloriesDayWriter(
                    DailyAggregator(Source(listOf(HcDailyAggregate(day, mapOf(HcMetric.ENERGY_ACTIVE_KCAL to 200.0))))),
                    runner,
                    database,
                    clock(),
                    { setOf(CaloriesSyncer.PERMISSION_READ_TOTAL, CaloriesSyncer.PERMISSION_READ_ACTIVE) },
                    HourlyDayWriter(Source(emptyList()), runner, database, clock()),
                )

            writer.drain(listOf(day))

            val stored = database.caloriesDao().observeDailySnapshot(listOf(day)).single()
            assertThat(stored.activeKcal).isEqualTo(200.0)
            assertThat(stored.totalKcal).isNull()
            database.close()
        }
}
