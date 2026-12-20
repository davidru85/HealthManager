package com.ruizurraca.healthmanager.core.healthconnect.testing

import android.annotation.SuppressLint
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.aggregate.AggregationResultGroupedByDuration
import androidx.health.connect.client.aggregate.AggregationResultGroupedByPeriod
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.request.AggregateGroupByDurationRequest
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.response.ReadRecordsResponse
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Energy
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.reflect.KClass

/**
 * Answers `aggregateGroupByDuration` from the delegate's records (SC-11): `FakeHealthConnectClient`
 * refuses that call until an override is installed, and a stub cannot place buckets the way the
 * platform does.
 *
 * Buckets follow the platform rule recorded in V-14: anchored at the range start, one hour of real
 * time each, covering `[start, start + 1 h)`. A record belongs whole to the bucket of its start
 * time, and the record's own offset decides the wall clock the caller reads. The platform splits an
 * interval that crosses a boundary; this double deliberately does not, so a test that needs a split
 * says so instead of inheriting it.
 *
 * Every supported metric is reported for every bucket; the caller keeps the ones it asked for. The
 * metrics that were actually requested are asserted through [requests].
 *
 * The `@SuppressLint("RestrictedApi")` is scoped to this file and is not a way past a defect: the
 * SDK marks `AggregationResult`, its two bucket types and `AggregateMetric.metricKey` as
 * `@RestrictTo(LIBRARY_GROUP)` and ships no public factory, while `connect-testing`'s own samples
 * construct them exactly this way. A test double for an SDK response cannot avoid it, and the
 * alternative — hand-building the project's DTOs — would stop testing the real mapping.
 */
@SuppressLint("RestrictedApi")
class HourlyAggregatingHealthConnectClient(
    private val delegate: HealthConnectClient,
    private val range: ClosedRange<LocalDateTime>,
    private val zone: ZoneId = ZoneOffset.UTC,
) : HealthConnectClient by delegate {
    val requests: MutableList<AggregateGroupByDurationRequest> = mutableListOf()

    private val from: Instant = range.start.atZone(zone).toInstant()
    private val to: Instant = range.endInclusive.atZone(zone).toInstant()

    override suspend fun aggregateGroupByDuration(
        request: AggregateGroupByDurationRequest,
    ): List<AggregationResultGroupedByDuration> {
        requests += request
        val buckets = linkedMapOf<Instant, MutableBucket>()
        collect(buckets, StepsRecord::class) { it.startTime to it.startZoneOffset }
        collect(buckets, TotalCaloriesBurnedRecord::class) { it.startTime to it.startZoneOffset }
        collect(buckets, ActiveCaloriesBurnedRecord::class) { it.startTime to it.startZoneOffset }
        return buckets.entries
            .sortedBy { it.key }
            .filter { (start) -> start >= from && start < to }
            .map { (start, bucket) ->
                AggregationResultGroupedByDuration(
                    result =
                        AggregationResult(
                            longValues = bucket.longs,
                            doubleValues = bucket.doubles,
                            dataOrigins = emptySet(),
                        ),
                    startTime = start,
                    endTime = minOf(start + BUCKET, to),
                    zoneOffset = bucket.offset ?: ZoneOffset.UTC,
                )
            }
    }

    private suspend fun <T : Record> collect(
        buckets: MutableMap<Instant, MutableBucket>,
        kclass: KClass<T>,
        startAndOffset: (T) -> Pair<Instant, ZoneOffset?>,
    ) {
        readAll(kclass).forEach { record ->
            val (recordStart, offset) = startAndOffset(record)
            val bucket = buckets.getOrPut(bucketStart(recordStart)) { MutableBucket() }
            bucket.offset = bucket.offset ?: offset
            addValue(bucket, record)
        }
    }

    private fun addValue(
        bucket: MutableBucket,
        record: Record,
    ) {
        when (record) {
            is StepsRecord ->
                bucket.longs[StepsRecord.COUNT_TOTAL.metricKey] =
                    (bucket.longs[StepsRecord.COUNT_TOTAL.metricKey] ?: 0L) + record.count
            is TotalCaloriesBurnedRecord -> addEnergy(bucket, TotalCaloriesBurnedRecord.ENERGY_TOTAL, record)
            is ActiveCaloriesBurnedRecord ->
                addEnergy(bucket, ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL, record)
            else -> Unit
        }
    }

    private fun addEnergy(
        bucket: MutableBucket,
        metric: AggregateMetric<Energy>,
        record: Record,
    ) {
        val kcal =
            when (record) {
                is TotalCaloriesBurnedRecord -> record.energy.inKilocalories
                is ActiveCaloriesBurnedRecord -> record.energy.inKilocalories
                else -> return
            }
        bucket.doubles[metric.metricKey] = (bucket.doubles[metric.metricKey] ?: 0.0) + kcal
    }

    /**
     * The daily call, aggregated from the same records per local day. Present so a test can assert
     * the metric mapping of both aggregation paths through the real implementation instead of a
     * hand-built DTO.
     */
    override suspend fun aggregateGroupByPeriod(
        request: AggregateGroupByPeriodRequest,
    ): List<AggregationResultGroupedByPeriod> {
        periodRequests += request
        val buckets = linkedMapOf<LocalDate, MutableBucket>()
        collectByDay(buckets, StepsRecord::class) { it.startTime to it.startZoneOffset }
        collectByDay(buckets, TotalCaloriesBurnedRecord::class) { it.startTime to it.startZoneOffset }
        collectByDay(buckets, ActiveCaloriesBurnedRecord::class) { it.startTime to it.startZoneOffset }
        return buckets.entries
            .sortedBy { it.key }
            .map { (day, bucket) ->
                AggregationResultGroupedByPeriod(
                    result =
                        AggregationResult(
                            longValues = bucket.longs,
                            doubleValues = bucket.doubles,
                            dataOrigins = emptySet(),
                        ),
                    startTime = day.atStartOfDay(),
                    endTime = day.plusDays(1).atStartOfDay(),
                )
            }
    }

    val periodRequests: MutableList<AggregateGroupByPeriodRequest> = mutableListOf()

    private suspend fun <T : Record> collectByDay(
        buckets: MutableMap<LocalDate, MutableBucket>,
        kclass: KClass<T>,
        startAndOffset: (T) -> Pair<Instant, ZoneOffset?>,
    ) {
        readAll(kclass).forEach { record ->
            val (recordStart, offset) = startAndOffset(record)
            val day = recordStart.atOffset(offset ?: ZoneOffset.UTC).toLocalDate()
            addValue(buckets.getOrPut(day) { MutableBucket() }, record)
        }
    }

    private suspend fun <T : Record> readAll(kclass: KClass<T>): List<T> {
        val records = mutableListOf<T>()
        var token: String? = null
        do {
            val response: ReadRecordsResponse<T> =
                delegate.readRecords(
                    ReadRecordsRequest(
                        recordType = kclass,
                        timeRangeFilter = TimeRangeFilter.between(from, to),
                        pageSize = PAGE_SIZE,
                        pageToken = token,
                    ),
                )
            records += response.records
            token = response.pageToken
        } while (token != null)
        return records
    }

    private fun bucketStart(start: Instant): Instant =
        from + BUCKET.multipliedBy(Duration.between(from, start).toMinutes() / 60)

    private class MutableBucket {
        val longs: MutableMap<String, Long> = mutableMapOf()
        val doubles: MutableMap<String, Double> = mutableMapOf()
        var offset: ZoneOffset? = null
    }

    private companion object {
        val BUCKET: Duration = Duration.ofHours(1)
        const val PAGE_SIZE = 1000
    }
}
