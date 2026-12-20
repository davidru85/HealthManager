package com.ruizurraca.healthmanager.core.data.repository

import com.ruizurraca.healthmanager.core.data.di.DefaultDispatcher
import com.ruizurraca.healthmanager.core.data.mapping.toDomain
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.dao.SourcePriorityDao
import com.ruizurraca.healthmanager.core.domain.metrics.HeartRateChartMath
import com.ruizurraca.healthmanager.core.domain.metrics.PreferredBucket
import com.ruizurraca.healthmanager.core.domain.metrics.PreferredBucketSelection
import com.ruizurraca.healthmanager.core.domain.repository.HeartRateRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import com.ruizurraca.healthmanager.core.model.HeartRatePoint
import com.ruizurraca.healthmanager.core.model.HeartRateRange
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

class HeartRateRepositoryImpl
    @Inject
    constructor(
        private val databaseAccess: DatabaseAccess,
        private val database: com.ruizurraca.healthmanager.core.database.HealthDatabase,
        @param:DefaultDispatcher private val default: CoroutineDispatcher,
    ) : HeartRateRepository {
        override fun observeDaily(days: ClosedRange<LocalDate>): Flow<List<HeartRateDaily>> =
            databaseAccess
                .observe { it.heartRateDao().observeDaily(days.start, days.endInclusive) }
                .map { rows -> rows.map { it.toDomain() } }
                .flowOn(default)
                .distinctUntilChanged()

        /**
         * Detail samples win when the range has any; otherwise the preferred origin's buckets are
         * condensed into one range. Nothing here sums two origins: the selection already chose one
         * bucket per start (SC-57), and the arithmetic below is the bucket rule the resolver uses.
         */
        override fun observeRange(
            start: Instant,
            end: Instant,
        ): Flow<HeartRateRange?> =
            databaseAccess
                .observe { database ->
                    combine(
                        database.heartRateRangeDao().observeSamplesInRange(start.toEpochMilli(), end.toEpochMilli()),
                        database.heartRateRangeDao().observeBucketsInRange(
                            start.toEpochMilli(),
                            end.toEpochMilli(),
                        ),
                    ) { samples, buckets -> samples to buckets }
                }.map { (samples, buckets) ->
                    val points = samples.map { HeartRatePoint(Instant.ofEpochMilli(it.timeEpochMs), it.bpm.toDouble()) }
                    if (points.isNotEmpty()) {
                        rangeOf(start, end, points, fromBuckets = false) { points.map { it.bpm.toInt() } }
                    } else {
                        val ranks =
                            database
                                .sourcePriorityDao()
                                .ordered(HealthDataType.HEART_RATE.name)
                                .withIndex()
                                .associate { (i, origin) -> origin to i }
                        val winners =
                            PreferredBucketSelection.pick(
                                buckets.map {
                                    PreferredBucket(
                                        originPackage = it.originPackage,
                                        bucketStart = Instant.ofEpochMilli(it.bucketStartEpochMs),
                                        minBpm = it.minBpm,
                                        bpmSum = it.bpmSum,
                                        avgBpm = it.avgBpm,
                                        maxBpm = it.maxBpm,
                                        samplesCount = it.samplesCount,
                                    )
                                },
                                ranks,
                            )
                        if (winners.isEmpty()) {
                            null
                        } else {
                            val bucketPoints =
                                winners.map { HeartRatePoint(it.bucketStart, it.avgBpm.toDouble()) }
                            val count = winners.sumOf { it.samplesCount }.toLong()
                            val sum = winners.sumOf { it.bpmSum }
                            val avg = if (count == 0L) 0 else ((2 * sum + count) / (2 * count)).toInt()
                            HeartRateRange(
                                start = start,
                                end = end,
                                points = bucketPoints,
                                minBpm = winners.minOf { it.minBpm },
                                avgBpm = avg,
                                maxBpm = winners.maxOf { it.maxBpm },
                                fromBuckets = true,
                            )
                        }
                    }
                }.flowOn(default)
                .distinctUntilChanged()

        private fun rangeOf(
            start: Instant,
            end: Instant,
            points: List<HeartRatePoint>,
            fromBuckets: Boolean,
            bpm: (List<HeartRatePoint>) -> List<Int>,
        ): HeartRateRange {
            val values = bpm(points)
            return HeartRateRange(
                start = start,
                end = end,
                points = points,
                minBpm = values.min(),
                avgBpm = HeartRateChartMath.average(values),
                maxBpm = values.max(),
                fromBuckets = fromBuckets,
            )
        }
    }
