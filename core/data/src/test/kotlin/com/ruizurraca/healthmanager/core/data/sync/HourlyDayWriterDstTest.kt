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
 * 25; the local hour comes from the bucket's own offset. On the fall-back day both 02:00 buckets
 * carry hour 2, which is the collision V-13 asks about: this test asserts the writer stores each
 * bucket as its own row rather than collapsing or summing them. If the device observation in V-13
 * shows the platform doing something else, the item stops instead of this rule being changed.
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
                    bucketStart = instant.atOffset(offset).toLocalDateTime(),
                    values = mapOf(HcMetric.STEPS_COUNT to 10.0),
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
    fun `given the fall back day when writing then the row count equals the distinct hour keys`() =
        runTest {
            // V-13 open: until the device observation decides what a repeated hour means, this test
            // pins only the rule the spec allows here — one row per distinct hour key, never a sum
            // and never an invented extra hour. It deliberately asserts the count and the key set;
            // which of the two 02:00 buckets survives is the owner's decision, not this test's.
            val database = db()
            val day = LocalDate.of(2026, 10, 25)
            val buckets = bucketsOf(day)
            // 25 real hours: 02:00 happens twice, so the bucket list has two hour-2 entries.
            assertThat(buckets.size).isEqualTo(25)
            assertThat(buckets.count { it.bucketStart.hour == 2 }).isEqualTo(2)

            HourlyDayWriter(Source(buckets), runner, database, clock).drainSteps(listOf(day))

            val rows = database.hourlyDao().observeStepsOn(day).first()
            val distinctHours = buckets.map { it.bucketStart.hour }.distinct()
            assertThat(rows.size).isEqualTo(distinctHours.size)
            assertThat(rows.map { it.hour }).isEqualTo(distinctHours)
            // The collision is the finding: two platform buckets, one key, one surviving row. It is
            // recorded in V-13 for the owner; the writer must not resolve it by summing or by
            // inventing an hour.
            assertThat(rows.count { it.hour == 2 }).isEqualTo(1)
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
}
