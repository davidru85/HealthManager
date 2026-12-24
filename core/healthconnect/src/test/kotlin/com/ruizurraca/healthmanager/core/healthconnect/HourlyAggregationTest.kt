package com.ruizurraca.healthmanager.core.healthconnect

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateGroupByDurationRequest
import androidx.health.connect.client.testing.FakeHealthConnectClient
import androidx.health.connect.client.testing.populatedWithTestValues
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Energy
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcMetric
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.testing.HourlyAggregatingHealthConnectClient
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * The SDK boundary of the hourly tables (ADR-024): one call per range, one bucket per local hour, the
 * metric mapping of `aggregateDaily`, and the bucket boundary rule recorded in V-14.
 */
@RunWith(RobolectricTestRunner::class)
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class HourlyAggregationTest {
    private val day = LocalDate.of(2020, 12, 15)
    private val start = day.atStartOfDay()
    private val endExclusive = day.plusDays(1).atStartOfDay()
    private val device = Device(Device.TYPE_UNKNOWN, manufacturer = null, model = null)

    private fun metadata() =
        Metadata.autoRecorded(device).populatedWithTestValues(
            dataOrigin = DataOrigin("com.test.watch"),
            lastModifiedTime = Instant.parse("2020-12-15T12:00:00Z"),
        )

    private fun steps(
        hour: Int,
        count: Long,
        offset: ZoneOffset = ZoneOffset.UTC,
    ) = StepsRecord(
        startTime = LocalDateTime.of(day, java.time.LocalTime.of(hour, 0)).toInstant(offset),
        startZoneOffset = offset,
        endTime = LocalDateTime.of(day, java.time.LocalTime.of(hour, 30)).toInstant(offset),
        endZoneOffset = offset,
        count = count,
        metadata = metadata(),
    )

    private fun totalCalories(
        hour: Int,
        kcal: Double,
    ) = TotalCaloriesBurnedRecord(
        startTime = LocalDateTime.of(day, java.time.LocalTime.of(hour, 0)).toInstant(ZoneOffset.UTC),
        startZoneOffset = ZoneOffset.UTC,
        endTime = LocalDateTime.of(day, java.time.LocalTime.of(hour, 30)).toInstant(ZoneOffset.UTC),
        endZoneOffset = ZoneOffset.UTC,
        energy = Energy.kilocalories(kcal),
        metadata = metadata(),
    )

    private fun stepsAt(
        start: String,
        end: String,
        count: Long,
        offset: ZoneOffset,
    ) = StepsRecord(
        startTime = Instant.parse(start),
        startZoneOffset = offset,
        endTime = Instant.parse(end),
        endZoneOffset = offset,
        count = count,
        metadata = metadata(),
    )

    private suspend fun fakeWith(
        range: ClosedRange<LocalDateTime> = start..endExclusive,
        zone: ZoneId = ZoneOffset.UTC,
        records: List<Record> = emptyList(),
    ): Pair<FakeHealthConnectClient, HourlyAggregatingHealthConnectClient> {
        val fake = FakeHealthConnectClient()
        if (records.isNotEmpty()) fake.insertRecords(records)
        return fake to HourlyAggregatingHealthConnectClient(fake, range, zone)
    }

    private fun dataSource(client: HourlyAggregatingHealthConnectClient) =
        HealthConnectDataSourceImpl(
            provider =
                HealthConnectClientProvider(
                    sdkStatus = { HealthConnectClient.SDK_AVAILABLE },
                    clientFactory = { client },
                ),
            io = kotlinx.coroutines.test.UnconfinedTestDispatcher(),
        )

    private fun expectedRequest(
        metrics: Set<androidx.health.connect.client.aggregate.AggregateMetric<*>>,
        from: LocalDateTime = start,
        to: LocalDateTime = endExclusive,
    ) = AggregateGroupByDurationRequest(
        metrics = metrics,
        timeRangeFilter = TimeRangeFilter.between(from, to),
        timeRangeSlicer = Duration.ofHours(1),
    )

    @Test
    fun `given a 24 h range when aggregating steps then one call yields one bucket per hour in order`() =
        runTest {
            val records = (0..23).map { steps(it, 10L + it) }
            val (_, client) = fakeWith(records = records)
            val dataSource = dataSource(client)

            val buckets =
                dataSource.aggregateHourly(HealthDataType.STEPS, start, endExclusive, setOf(HcRecordClass.STEPS))

            assertEquals(1, client.requests.size)
            assertEquals(
                listOf(expectedRequest(setOf(StepsRecord.COUNT_TOTAL))),
                client.requests,
            )
            assertEquals(24, buckets.size)
            assertEquals((0..23).map { start.plusHours(it.toLong()) }, buckets.map { it.bucketStart })
            assertEquals((0..23).map { 10.0 + it }, buckets.map { it.values.getValue(HcMetric.STEPS_COUNT) })
        }

    @Test
    fun `given active calories not granted when aggregating calories then only the total metric is requested`() =
        runTest {
            val (_, client) = fakeWith(records = listOf(totalCalories(9, 120.0)))
            val dataSource = dataSource(client)

            val buckets =
                dataSource.aggregateHourly(
                    HealthDataType.CALORIES,
                    start,
                    endExclusive,
                    setOf(HcRecordClass.CALORIES_TOTAL),
                )

            assertEquals(
                listOf(expectedRequest(setOf(TotalCaloriesBurnedRecord.ENERGY_TOTAL))),
                client.requests,
            )
            assertEquals(listOf(120.0), buckets.map { it.values.getValue(HcMetric.ENERGY_TOTAL_KCAL) })
            assertTrue(buckets.all { HcMetric.ENERGY_ACTIVE_KCAL !in it.values })
        }

    @Test
    fun `given active calories granted when aggregating calories then both metrics travel in one request`() =
        runTest {
            val (_, client) = fakeWith(records = listOf(totalCalories(9, 120.0)))
            val dataSource = dataSource(client)

            val buckets =
                dataSource.aggregateHourly(
                    HealthDataType.CALORIES,
                    start,
                    endExclusive,
                    setOf(HcRecordClass.CALORIES_TOTAL, HcRecordClass.CALORIES_ACTIVE),
                )

            assertEquals(1, client.requests.size)
            assertEquals(
                expectedRequest(
                    setOf(TotalCaloriesBurnedRecord.ENERGY_TOTAL, ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL),
                ),
                client.requests.single(),
            )
            assertEquals(start.plusHours(9), buckets.single().bucketStart)
        }

    @Test
    fun `given a type with no hourly mapping when aggregating then it is rejected`() =
        runTest {
            val (_, client) = fakeWith()
            val dataSource = dataSource(client)

            assertFailsWith<IllegalArgumentException> {
                dataSource.aggregateHourly(HealthDataType.WEIGHT, start, endExclusive, setOf(HcRecordClass.WEIGHT))
            }
            assertTrue(client.requests.isEmpty())
        }

    @Test
    fun `given an empty day when aggregating then no bucket is returned at all`() =
        runTest {
            val (_, client) = fakeWith()
            val dataSource = dataSource(client)

            val buckets =
                dataSource.aggregateHourly(HealthDataType.STEPS, start, endExclusive, setOf(HcRecordClass.STEPS))

            assertEquals(emptyList(), buckets)
        }

    @Test
    fun `given the fall back day when two buckets share a wall clock hour then neither is dropped or summed`() =
        runTest {
            // 2026-10-25 in Europe/Madrid: 02:00-03:00 happens twice. One record at 02:30 CEST
            // (00:30Z) and one at 02:30 CET (01:30Z).
            val dstDay = LocalDate.of(2026, 10, 25)
            val range = dstDay.atStartOfDay()..dstDay.plusDays(1).atStartOfDay()
            val madrid = ZoneId.of("Europe/Madrid")
            val before = ZoneOffset.ofHours(2)
            val after = ZoneOffset.ofHours(1)
            val first = stepsAt("2026-10-25T00:30:00Z", "2026-10-25T00:45:00Z", 100, before)
            val second = stepsAt("2026-10-25T01:30:00Z", "2026-10-25T01:45:00Z", 7, after)
            val (_, client) = fakeWith(range = range, zone = madrid, records = listOf(first, second))
            val dataSource = dataSource(client)

            val buckets =
                dataSource.aggregateHourly(
                    HealthDataType.STEPS,
                    range.start,
                    range.endInclusive,
                    setOf(HcRecordClass.STEPS),
                )

            // V-13: two platform buckets map to one (local_date, hour). The boundary keeps both,
            // untouched: deciding which survives is P11-08's job, never a silent collapse.
            assertEquals(2, buckets.size)
            assertEquals(listOf(2, 2), buckets.map { it.bucketStart.hour })
            assertEquals(listOf(100.0, 7.0), buckets.map { it.values.getValue(HcMetric.STEPS_COUNT) })
        }

    @Test
    fun `given a bucket boundary when aggregating then the hour owns its start and not the next one`() =
        runTest {
            // V-14: [09:00, 10:00) belongs to hour 9; the bucket that ends at 10:00 is a different
            // row, so a record at exactly 10:00 never adds to hour 9.
            val nine = steps(hour = 9, count = 50)
            val ten = steps(hour = 10, count = 70)
            val (_, client) = fakeWith(records = listOf(nine, ten))
            val dataSource = dataSource(client)

            val buckets =
                dataSource.aggregateHourly(HealthDataType.STEPS, start, endExclusive, setOf(HcRecordClass.STEPS))

            assertEquals(listOf(9, 10), buckets.map { it.bucketStart.hour })
            assertEquals(listOf(50.0, 70.0), buckets.map { it.values.getValue(HcMetric.STEPS_COUNT) })
        }

    @Test
    fun `given a total calories record when aggregating the day then the daily call maps kilocalories too`() =
        runTest {
            // `ENERGY_TOTAL` converts to an `Energy`, not a `Double`: mapping only `Double` made
            // every daily calorie row look like a day without data.
            val (_, client) = fakeWith(records = listOf(totalCalories(9, 120.0)))
            val dataSource = dataSource(client)

            val days = dataSource.aggregateDaily(HealthDataType.CALORIES, day..day, setOf(HcRecordClass.CALORIES_TOTAL))

            assertEquals(listOf(120.0), days.map { it.values.getValue(HcMetric.ENERGY_TOTAL_KCAL) })
        }

    @Test
    fun `given an empty range then aggregating is rejected before any sdk call`() =
        runTest {
            val (_, client) = fakeWith()
            val dataSource = dataSource(client)

            assertFailsWith<IllegalArgumentException> {
                dataSource.aggregateHourly(HealthDataType.STEPS, start, start, setOf(HcRecordClass.STEPS))
            }
            assertTrue(client.requests.isEmpty())
        }
}
