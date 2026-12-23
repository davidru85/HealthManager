package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.data.sync.calories.CaloriesDayWriter
import com.ruizurraca.healthmanager.core.data.sync.steps.StepsDayWriter
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.database.entity.HourlyCaloriesEntity
import com.ruizurraca.healthmanager.core.database.entity.HourlyStepsEntity
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDailyAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDurationAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcMetric
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

/**
 * The hourly tables are written only through a dirty day (ADR-024): one call per contiguous group,
 * one transaction per group, a day without buckets losing its rows and a real zero kept.
 */
@RunWith(RobolectricTestRunner::class)
class HourlyDayWriterTest {
    private val day = LocalDate.of(2026, 12, 14)
    private val next = day.plusDays(1)
    private val clock = Clock.fixed(Instant.parse("2026-12-20T00:00:00Z"), ZoneOffset.UTC)

    /** A stored row: the key is the bucket's instant, the date and hour are derived from it. */
    private fun stepsRow(
        date: LocalDate,
        hour: Int,
        total: Long,
    ) = HourlyStepsEntity(
        bucketStartEpochMs = date.atTime(hour, 0).toInstant(ZoneOffset.UTC).toEpochMilli(),
        localDate = date,
        hour = hour,
        utcOffsetSeconds = 0,
        total = total,
        computedAtEpochMs = 0,
    )

    private fun caloriesRow(
        date: LocalDate,
        hour: Int,
        totalKcal: Double,
        activeKcal: Double,
    ) = HourlyCaloriesEntity(
        bucketStartEpochMs = date.atTime(hour, 0).toInstant(ZoneOffset.UTC).toEpochMilli(),
        localDate = date,
        hour = hour,
        utcOffsetSeconds = 0,
        totalKcal = totalKcal,
        activeKcal = activeKcal,
        computedAtEpochMs = 0,
    )

    /** A UTC bucket: the instant is the local time at UTC, which is what the key stores. */
    private fun bucket(
        start: LocalDateTime,
        values: Map<HcMetric, Double>,
    ) = HcDurationAggregate(
        startEpochMs = start.toInstant(ZoneOffset.UTC).toEpochMilli(),
        utcOffsetSeconds = 0,
        bucketStart = start,
        values = values,
    )

    private class Source(
        var buckets: Map<LocalDate, List<HcDurationAggregate>> = emptyMap(),
        var daily: Map<LocalDate, Double> = emptyMap(),
    ) : HealthConnectDataSource by FailingSource() {
        val hourlyCalls = mutableListOf<Pair<LocalDateTime, LocalDateTime>>()
        val hourlyClasses = mutableListOf<Set<HcRecordClass>>()
        var failHourly = false

        fun failing(): Source = apply { failHourly = true }

        override suspend fun aggregateHourly(
            type: HealthDataType,
            start: LocalDateTime,
            endExclusive: LocalDateTime,
            recordClasses: Set<HcRecordClass>,
        ): List<HcDurationAggregate> {
            hourlyCalls += start to endExclusive
            hourlyClasses += recordClasses
            if (failHourly) error("hourly aggregate failed")
            return buckets
                .filterKeys { it >= start.toLocalDate() && it < endExclusive.toLocalDate() }
                .values
                .flatten()
                .filter { it.bucketStart >= start && it.bucketStart < endExclusive }
        }

        override suspend fun aggregateDaily(
            type: HealthDataType,
            days: ClosedRange<LocalDate>,
            recordClasses: Set<HcRecordClass>,
        ): List<HcDailyAggregate> =
            daily.filterKeys { it in days }.map { (date, value) ->
                HcDailyAggregate(date, mapOf(HcMetric.STEPS_COUNT to value))
            }
    }

    private fun db() =
        androidx.room3.Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
            .allowMainThreadQueries()
            .build()

    private val runner =
        object : TransactionRunner {
            override suspend fun <T> run(block: suspend () -> T): T = block()
        }

    private fun steps(
        date: LocalDate,
        hour: Int,
        total: Double,
    ) = bucket(date.atTime(hour, 0), mapOf(HcMetric.STEPS_COUNT to total))

    private fun writer(
        source: Source,
        database: HealthDatabase,
    ) = HourlyDayWriter(source, runner, database, clock)

    @Test
    fun `given three contiguous dirty days when draining steps then one call covers the group`() =
        runTest {
            val database = db()
            val source =
                Source(
                    buckets =
                        listOf(day, next, next.plusDays(1)).associateWith { date ->
                            listOf(steps(date, hour = 9, total = 10.0))
                        },
                )

            writer(source, database).drainSteps(listOf(day, next, next.plusDays(1)))

            assertThat(source.hourlyCalls.size).isEqualTo(1)
            assertThat(source.hourlyCalls.single())
                .isEqualTo(day.atStartOfDay() to next.plusDays(2).atStartOfDay())
            assertThat(source.hourlyClasses.single()).isEqualTo(setOf(HcRecordClass.STEPS))
            assertThat(database.hourlyDao().countSteps()).isEqualTo(3)
            database.close()
        }

    @Test
    fun `given buckets at 00 09 and 23 when draining a day then exactly three rows exist`() =
        runTest {
            val database = db()
            val source =
                Source(
                    buckets =
                        mapOf(
                            day to
                                listOf(
                                    steps(day, hour = 0, total = 1.0),
                                    steps(day, hour = 9, total = 2.0),
                                    steps(day, hour = 23, total = 3.0),
                                ),
                        ),
                )

            writer(source, database).drainSteps(listOf(day))

            val rows = database.hourlyDao().observeStepsOn(day).first()
            assertThat(rows.map { it.hour }).isEqualTo(listOf(0, 9, 23))
            assertThat(rows.map { it.total }).isEqualTo(listOf(1L, 2L, 3L))
            database.close()
        }

    @Test
    fun `given an hour whose bucket disappears then its row is deleted on the next drain`() =
        runTest {
            val database = db()
            val source =
                Source(
                    buckets =
                        mapOf(
                            day to
                                listOf(
                                    steps(day, hour = 0, total = 1.0),
                                    steps(day, hour = 9, total = 2.0),
                                ),
                        ),
                )

            writer(source, database).drainSteps(listOf(day))
            source.buckets = mapOf(day to listOf(steps(day, hour = 0, total = 1.0)))
            writer(source, database).drainSteps(listOf(day))

            assertThat(
                database
                    .hourlyDao()
                    .observeStepsOn(day)
                    .first()
                    .map { it.hour },
            ).isEqualTo(listOf(0))
            database.close()
        }

    @Test
    fun `given a real zero hour then a row with total 0 is stored`() =
        runTest {
            val database = db()
            val source = Source(buckets = mapOf(day to listOf(steps(day, hour = 5, total = 0.0))))

            writer(source, database).drainSteps(listOf(day))

            val row =
                database
                    .hourlyDao()
                    .observeStepsOn(day)
                    .first()
                    .single()
            assertThat(row.total).isEqualTo(0L)
            assertThat(row.hour).isEqualTo(5)
            database.close()
        }

    @Test
    fun `given a day with no bucket then it has no hourly row`() =
        runTest {
            val database = db()
            val source = Source(buckets = emptyMap())

            writer(source, database).drainSteps(listOf(day))

            assertThat(database.hourlyDao().observeStepsOn(day).first()).isEqualTo(emptyList())
            database.close()
        }

    @Test
    fun `given a bucket without the step metric then it is skipped`() =
        runTest {
            val database = db()
            val source =
                Source(
                    buckets =
                        mapOf(
                            day to
                                listOf(
                                    bucket(day.atTime(9, 0), mapOf(HcMetric.ENERGY_TOTAL_KCAL to 3.0)),
                                ),
                        ),
                )

            writer(source, database).drainSteps(listOf(day))

            assertThat(database.hourlyDao().observeStepsOn(day).first()).isEqualTo(emptyList())
            database.close()
        }

    @Test
    fun `given only active calories when draining then total kcal is null`() =
        runTest {
            val database = db()
            val source =
                Source(
                    buckets =
                        mapOf(
                            day to
                                listOf(
                                    bucket(
                                        day.atTime(9, 0),
                                        mapOf(HcMetric.ENERGY_ACTIVE_KCAL to 120.0),
                                    ),
                                ),
                        ),
                )

            writer(source, database)
                .drainCalories(listOf(day), setOf(HcRecordClass.CALORIES_ACTIVE))

            val row =
                database
                    .hourlyDao()
                    .observeCaloriesOn(day)
                    .first()
                    .single()
            assertThat(row.totalKcal).isEqualTo(null)
            assertThat(row.activeKcal).isEqualTo(120.0)
            assertThat(source.hourlyClasses.single()).isEqualTo(setOf(HcRecordClass.CALORIES_ACTIVE))
            database.close()
        }

    @Test
    fun `given both energy metrics when draining then both are stored in one row`() =
        runTest {
            val database = db()
            val source =
                Source(
                    buckets =
                        mapOf(
                            day to
                                listOf(
                                    bucket(
                                        day.atTime(9, 0),
                                        mapOf(
                                            HcMetric.ENERGY_TOTAL_KCAL to 300.0,
                                            HcMetric.ENERGY_ACTIVE_KCAL to 120.0,
                                        ),
                                    ),
                                ),
                        ),
                )

            writer(source, database)
                .drainCalories(listOf(day), setOf(HcRecordClass.CALORIES_TOTAL, HcRecordClass.CALORIES_ACTIVE))

            val row =
                database
                    .hourlyDao()
                    .observeCaloriesOn(day)
                    .first()
                    .single()
            assertThat(row.totalKcal).isEqualTo(300.0)
            assertThat(row.activeKcal).isEqualTo(120.0)
            database.close()
        }

    @Test
    fun `given hourly rows already stored when the aggregate fails then nothing changes`() =
        runTest {
            val database = db()
            val stored = stepsRow(day, 9, 42)
            database.hourlyDao().upsertSteps(listOf(stored))
            val source = Source().failing()

            val failure = runCatching { writer(source, database).drainSteps(listOf(day)) }

            assertThat(failure.isFailure).isEqualTo(true)
            assertThat(database.hourlyDao().observeStepsOn(day).first()).isEqualTo(listOf(stored))
            database.close()
        }

    @Test
    fun `given the same buckets twice when draining then the hourly table is identical`() =
        runTest {
            val database = db()
            val source = Source(buckets = mapOf(day to listOf(steps(day, hour = 7, total = 11.0))))

            writer(source, database).drainSteps(listOf(day))
            val first = database.hourlyDao().observeStepsOn(day).first()
            writer(source, database).drainSteps(listOf(day))
            val second = database.hourlyDao().observeStepsOn(day).first()

            assertThat(second).isEqualTo(first)
            database.close()
        }

    @Test
    fun `given a stale hour when a day loses all its buckets then every row of the day is gone`() =
        runTest {
            val database = db()
            database.hourlyDao().upsertSteps(listOf(stepsRow(day, 9, 5)))
            database.hourlyDao().upsertCalories(listOf(caloriesRow(day, 9, 5.0, 1.0)))
            val source = Source(buckets = emptyMap())

            writer(source, database).drainSteps(listOf(day))
            writer(source, database).drainCalories(listOf(day), setOf(HcRecordClass.CALORIES_TOTAL))

            assertThat(database.hourlyDao().countSteps()).isEqualTo(0)
            assertThat(database.hourlyDao().countCalories()).isEqualTo(0)
            database.close()
        }

    @Test
    fun `given a dirty day when the steps writer drains then the hours are recomputed after the daily row`() =
        runTest {
            val database = db()
            val source = Source(buckets = mapOf(day to listOf(steps(day, hour = 9, total = 12.0))))
            val stepsWriter =
                StepsDayWriter(
                    DailyAggregator(Source(daily = mapOf(day to 12.0))),
                    runner,
                    database,
                    clock,
                    writer(source, database),
                )

            stepsWriter.drain(listOf(day))

            assertThat(database.stepsDao().countDaily(day, day)).isEqualTo(1)
            assertThat(
                database
                    .hourlyDao()
                    .observeStepsOn(day)
                    .first()
                    .map { it.total },
            ).isEqualTo(listOf(12L))
            database.close()
        }

    @Test
    fun `given a dirty day when the calories writer drains then the hours use the granted classes`() =
        runTest {
            val database = db()
            val source =
                Source(
                    buckets =
                        mapOf(
                            day to
                                listOf(
                                    bucket(
                                        day.atTime(9, 0),
                                        mapOf(HcMetric.ENERGY_TOTAL_KCAL to 300.0),
                                    ),
                                ),
                        ),
                )
            val caloriesWriter =
                CaloriesDayWriter(
                    DailyAggregator(Source()),
                    runner,
                    database,
                    clock,
                    grantedPermissions = { emptySet() },
                    hourlyWriter = writer(source, database),
                )

            caloriesWriter.drain(listOf(day))

            assertThat(source.hourlyClasses.single()).isEqualTo(setOf(HcRecordClass.CALORIES_TOTAL))
            assertThat(
                database
                    .hourlyDao()
                    .observeCaloriesOn(day)
                    .first()
                    .map { it.totalKcal },
            ).isEqualTo(listOf(300.0))
            database.close()
        }

    @Test
    fun `given today is dirty when draining then the range ends now and not at midnight`() =
        runTest {
            val database = db()
            val source = Source()
            val now = Clock.fixed(Instant.parse("2026-12-14T14:36:00Z"), ZoneOffset.UTC)

            HourlyDayWriter(source, runner, database, now).drainSteps(listOf(day))

            assertThat(source.hourlyCalls.single()).isEqualTo(day.atStartOfDay() to day.atTime(14, 36))
            database.close()
        }
}
