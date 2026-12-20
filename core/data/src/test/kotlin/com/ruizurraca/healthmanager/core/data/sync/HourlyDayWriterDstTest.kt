package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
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
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * What an hour means on a day that is not 24 hours long (V-13, ADR-024). Both 2026 transitions in
 * `Europe/Madrid` run through the real writer into Room.
 *
 * The platform buckets by real time (V-14), so a 23-hour day has 23 buckets and a 25-hour day has
 * 25. ADR-024 was amended on 2026-12-20 (P11-08): a bucket's identity is its **start instant**, so
 * the fall-back day stores 25 rows, two of them with local hour 2, and nothing is collapsed or
 * summed. The daily total still equals the sum of the day's buckets, because those are distinct
 * hours, not duplicate data.
 */
@RunWith(RobolectricTestRunner::class)
class HourlyDayWriterDstTest {
    private val madrid: ZoneId = ZoneId.of("Europe/Madrid")
    private val clock = Clock.fixed(Instant.parse("2026-12-15T12:00:00Z"), madrid)

    private class Source(
        private val buckets: List<HcDurationAggregate>,
    ) : HealthConnectDataSource by FailingSource() {
        override suspend fun aggregateHourly(
            type: HealthDataType,
            start: LocalDateTime,
            endExclusive: LocalDateTime,
            recordClasses: Set<HcRecordClass>,
        ): List<HcDurationAggregate> = buckets.filter { it.bucketStart >= start && it.bucketStart < endExclusive }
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

    /**
     * One bucket per real hour of [date] in [madrid], the way the platform slices it: the range is
     * the local day, and each bucket's start is a real hour later than the previous one.
     */
    private fun bucketsOf(date: LocalDate): List<HcDurationAggregate> {
        val start = date.atStartOfDay(madrid).toInstant()
        val end = date.plusDays(1).atStartOfDay(madrid).toInstant()
        return generateSequence(start) { it.plusSeconds(3_600) }
            .takeWhile { it < end }
            .map { instant ->
                val offset = madrid.rules.getOffset(instant)
                HcDurationAggregate(
                    startEpochMs = instant.toEpochMilli(),
                    utcOffsetSeconds = offset.totalSeconds,
                    bucketStart = instant.atOffset(offset).toLocalDateTime(),
                    values = mapOf(HcMetric.STEPS_COUNT to PER_BUCKET.toDouble()),
                )
            }.toList()
    }

    @Test
    fun `given the spring forward day when writing then the hours Health Connect returns are stored once each`() =
        runTest {
            val database = db()
            val day = LocalDate.of(2026, 3, 29)
            val buckets = bucketsOf(day)
            // 23 real hours: 02:00 never happens, so no bucket may claim it.
            assertThat(buckets.size).isEqualTo(23)

            HourlyDayWriter(Source(buckets), runner, database, clock).drainSteps(listOf(day))

            val rows = database.hourlyDao().observeStepsOn(day).first()
            assertThat(rows.map { it.hour }).isEqualTo(buckets.map { it.bucketStart.hour })
            assertThat(rows.map { it.hour }.contains(2)).isEqualTo(false)
            assertThat(rows.size).isEqualTo(rows.map { it.hour }.distinct().size)
            database.close()
        }

    @Test
    fun `given the fall back day then all 25 buckets are stored and two of them carry local hour 2`() =
        runTest {
            val database = db()
            val day = LocalDate.of(2026, 10, 25)
            val buckets = bucketsOf(day)
            assertThat(buckets.size).isEqualTo(25)
            assertThat(buckets.count { it.bucketStart.hour == 2 }).isEqualTo(2)

            HourlyDayWriter(Source(buckets), runner, database, clock).drainSteps(listOf(day))

            val rows = database.hourlyDao().observeStepsOn(day).first()
            // ADR-024 amended: the instant is the key, so nothing collapses and nothing is summed.
            assertThat(rows.size).isEqualTo(25)
            assertThat(rows.count { it.hour == 2 }).isEqualTo(2)
            assertThat(rows.map { it.bucketStartEpochMs }.distinct().size).isEqualTo(25)
            val hourTwos = rows.filter { it.hour == 2 }.map { it.bucketStartEpochMs }
            assertThat(hourTwos[1] - hourTwos[0]).isEqualTo(3_600_000L)
            database.close()
        }

    @Test
    fun `given the spring forward day then all 23 buckets are stored with no hour 2`() =
        runTest {
            val database = db()
            val day = LocalDate.of(2026, 3, 29)
            val buckets = bucketsOf(day)
            assertThat(buckets.size).isEqualTo(23)

            HourlyDayWriter(Source(buckets), runner, database, clock).drainSteps(listOf(day))

            val rows = database.hourlyDao().observeStepsOn(day).first()
            assertThat(rows.size).isEqualTo(23)
            assertThat(rows.any { it.hour == 2 }).isEqualTo(false)
            database.close()
        }

    @Test
    fun `given the fall back day then the daily total equals the sum of its 25 buckets`() =
        runTest {
            val database = db()
            val day = LocalDate.of(2026, 10, 25)
            val buckets = bucketsOf(day)
            val writer = HourlyDayWriter(Source(buckets), runner, database, clock)
            writer.drainSteps(listOf(day))

            val rows = database.hourlyDao().observeStepsOn(day).first()
            val summed = rows.sumOf { it.total }

            // Distinct real hours, so summing them is correct and equals 25 x the per-bucket value.
            assertThat(summed).isEqualTo(25L * PER_BUCKET)
            database.close()
        }

    @Test
    fun `given the fall back day when the same buckets are drained twice then the table is identical`() =
        runTest {
            val database = db()
            val day = LocalDate.of(2026, 10, 25)
            val buckets = bucketsOf(day)
            val writer = HourlyDayWriter(Source(buckets), runner, database, clock)

            writer.drainSteps(listOf(day))
            val first = database.hourlyDao().observeStepsOn(day).first()
            writer.drainSteps(listOf(day))
            val second = database.hourlyDao().observeStepsOn(day).first()

            assertThat(second).isEqualTo(first)
            database.close()
        }

    @Test
    fun `given the spring forward day when computing the range then it spans exactly one local date`() =
        runTest {
            val day = LocalDate.of(2026, 3, 29)
            val start = day.atStartOfDay(madrid).toInstant()
            val end = day.plusDays(1).atStartOfDay(madrid).toInstant()

            // A 23-hour day: the range is one calendar date but not 24 hours of real time.
            assertThat(
                java.time.Duration
                    .between(start, end)
                    .toHours(),
            ).isEqualTo(23)
            assertThat(start.atZone(madrid).toLocalDate()).isEqualTo(day)
            assertThat(end.atZone(madrid).toLocalDate()).isEqualTo(day.plusDays(1))
        }

    @Test
    fun `given a 23 hour day when mapping buckets then hour 24 is absent and the last is 23`() =
        runTest {
            val database = db()
            val day = LocalDate.of(2026, 3, 29)
            val buckets = bucketsOf(day)

            HourlyDayWriter(Source(buckets), runner, database, clock).drainSteps(listOf(day))

            val hours =
                database
                    .hourlyDao()
                    .observeStepsOn(day)
                    .first()
                    .map { it.hour }
            assertThat(hours.contains(24)).isEqualTo(false)
            assertThat(hours.last()).isEqualTo(23)
            database.close()
        }

    @Test
    fun `given a 25 hour day when mapping buckets then every stored hour stays within 0 to 23`() =
        runTest {
            val database = db()
            val day = LocalDate.of(2026, 10, 25)
            val buckets = bucketsOf(day)

            HourlyDayWriter(Source(buckets), runner, database, clock).drainSteps(listOf(day))

            val hours =
                database
                    .hourlyDao()
                    .observeStepsOn(day)
                    .first()
                    .map { it.hour }
            assertThat(hours.all { it in 0..23 }).isEqualTo(true)
            database.close()
        }

    @Test
    fun `given the fall back day when writing calories then 25 rows survive too`() =
        runTest {
            val database = db()
            val day = LocalDate.of(2026, 10, 25)
            // Same instants as the steps case, with each bucket's calorie figures.
            val buckets =
                bucketsOf(day).map {
                    it.copy(
                        values =
                            mapOf(
                                HcMetric.ENERGY_TOTAL_KCAL to 100.0,
                                HcMetric.ENERGY_ACTIVE_KCAL to 40.0,
                            ),
                    )
                }

            HourlyDayWriter(Source(buckets), runner, database, clock)
                .drainCalories(listOf(day), setOf(HcRecordClass.CALORIES_TOTAL, HcRecordClass.CALORIES_ACTIVE))

            val rows = database.hourlyDao().observeCaloriesOn(day).first()
            // The same instant key, so the calorie table keeps both 02:00 buckets as well.
            assertThat(rows.size).isEqualTo(25)
            assertThat(rows.count { it.hour == 2 }).isEqualTo(2)
            database.close()
        }

    private companion object {
        /** One value per bucket, so a summed day is easy to check in one assertion. */
        const val PER_BUCKET = 10L
    }
}
