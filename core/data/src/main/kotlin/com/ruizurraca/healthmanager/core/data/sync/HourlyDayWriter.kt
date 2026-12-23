package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.database.entity.HourlyCaloriesEntity
import com.ruizurraca.healthmanager.core.database.entity.HourlyStepsEntity
import com.ruizurraca.healthmanager.core.domain.sync.groupContiguousDays
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcDurationAggregate
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcMetric
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Recomputes the hourly tables for dirty days (ADR-024): one `aggregateGroupByDuration` call per
 * contiguous group of at most 31 days, then one transaction that deletes those days' hours and
 * writes the buckets.
 *
 * The read happens before the transaction and a failing call leaves the days untouched, so the
 * syncer's `dirty_day` queue still lists them. Values come from the aggregate, never from summing
 * `steps_record` or `calories_record`.
 */
class HourlyDayWriter(
    private val dataSource: HealthConnectDataSource,
    private val transactionRunner: TransactionRunner,
    private val database: HealthDatabase,
    private val clock: Clock,
    private val zone: () -> ZoneId = { clock.zone },
) : HourlyWriter {
    override suspend fun drainSteps(pending: List<LocalDate>) {
        drain(HealthDataType.STEPS, pending, setOf(HcRecordClass.STEPS))
    }

    override suspend fun drainCalories(
        pending: List<LocalDate>,
        recordClasses: Set<HcRecordClass>,
    ) {
        drain(HealthDataType.CALORIES, pending, recordClasses)
    }

    private suspend fun drain(
        type: HealthDataType,
        pending: List<LocalDate>,
        recordClasses: Set<HcRecordClass>,
    ) {
        val now = LocalDateTime.ofInstant(clock.instant(), zone())
        groupContiguousDays(pending, DailyAggregator.MAX_RANGE_DAYS).forEach { group ->
            val start = group.start.atStartOfDay()
            // Never past now: the platform derives basal energy for hours that have not happened.
            val endExclusive = minOf(group.endInclusive.plusDays(1).atStartOfDay(), now)
            val buckets =
                if (start < endExclusive) {
                    dataSource.aggregateHourly(type, start, endExclusive, recordClasses)
                } else {
                    emptyList()
                }
            val dates = daysOf(group)
            transactionRunner.run {
                when (type) {
                    HealthDataType.STEPS -> {
                        database.hourlyDao().deleteSteps(dates)
                        database.hourlyDao().upsertSteps(toStepsRows(buckets))
                    }

                    HealthDataType.CALORIES -> {
                        database.hourlyDao().deleteCalories(dates)
                        database.hourlyDao().upsertCalories(toCaloriesRows(buckets))
                    }

                    else -> Unit
                }
            }
        }
    }

    private fun toStepsRows(buckets: List<HcDurationAggregate>): List<HourlyStepsEntity> =
        buckets.mapNotNull { bucket ->
            bucket.values[HcMetric.STEPS_COUNT]?.let { total ->
                // A bucket that came back without the metric is not a zero: it is skipped here and
                // its hour keeps no row. A bucket that really reports 0 stores 0.
                HourlyStepsEntity(
                    bucketStartEpochMs = bucket.startEpochMs,
                    localDate = bucket.bucketStart.toLocalDate(),
                    hour = bucket.bucketStart.hour,
                    utcOffsetSeconds = bucket.utcOffsetSeconds,
                    total = total.toLong(),
                    computedAtEpochMs = clock.millis(),
                )
            }
        }

    private fun toCaloriesRows(buckets: List<HcDurationAggregate>): List<HourlyCaloriesEntity> =
        buckets.mapNotNull { bucket ->
            val total = bucket.values[HcMetric.ENERGY_TOTAL_KCAL]
            val active = bucket.values[HcMetric.ENERGY_ACTIVE_KCAL]
            // "Neither figure" is the only case that has no row; null total with a real active value
            // stays, because that is what an active-only permission actually recorded.
            if (total == null && active == null) {
                null
            } else {
                HourlyCaloriesEntity(
                    bucketStartEpochMs = bucket.startEpochMs,
                    localDate = bucket.bucketStart.toLocalDate(),
                    hour = bucket.bucketStart.hour,
                    utcOffsetSeconds = bucket.utcOffsetSeconds,
                    totalKcal = total,
                    activeKcal = active,
                    computedAtEpochMs = clock.millis(),
                )
            }
        }

    private fun daysOf(range: ClosedRange<LocalDate>): List<LocalDate> =
        generateSequence(range.start) { it.plusDays(1) }
            .takeWhile { it <= range.endInclusive }
            .toList()
}
