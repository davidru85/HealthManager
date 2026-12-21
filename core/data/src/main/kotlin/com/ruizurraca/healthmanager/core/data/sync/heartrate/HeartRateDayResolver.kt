package com.ruizurraca.healthmanager.core.data.sync.heartrate

import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.database.dao.HeartRateDao
import com.ruizurraca.healthmanager.core.database.dao.RestingHeartRateDao
import com.ruizurraca.healthmanager.core.database.dao.SourcePriorityDao
import com.ruizurraca.healthmanager.core.database.entity.DailyHeartRateEntity
import com.ruizurraca.healthmanager.core.domain.HeartRateMinuteDeduplicator
import com.ruizurraca.healthmanager.core.domain.HrSample
import com.ruizurraca.healthmanager.core.domain.SourcePriority
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.Clock
import java.time.Instant
import java.time.LocalDate

/**
 * Resolves one run of dirty days: per-UTC-minute dedup on the current priority, then the summary
 * from the surviving samples only. A day whose samples are all duplicates has no summary, not zero.
 */
class HeartRateDayResolver(
    private val heartRateDao: HeartRateDao,
    private val restingHeartRateDao: RestingHeartRateDao,
    private val sourcePriorityDao: SourcePriorityDao,
    private val transactionRunner: TransactionRunner,
    private val clock: Clock,
    private val sourcePriorityStore: com.ruizurraca.healthmanager.core.data.sync.SourcePriorityStore? = null,
) {
    suspend fun resolve(days: Set<LocalDate>) {
        if (days.isEmpty()) return
        transactionRunner.run {
            heartRateDao.clearDuplicateFlags(days.toList())
            val samples = heartRateDao.samplesWithOrigin(days.toList())
            sourcePriorityStore?.appendNewOrigins(
                HealthDataType.HEART_RATE,
                samples.map { it.originPackage }.distinct(),
            )
            val priority = SourcePriority(sourcePriorityDao.ordered(HealthDataType.HEART_RATE.name))
            val deduplicator = HeartRateMinuteDeduplicator(priority)
            val duplicateIds =
                deduplicator.duplicates(
                    samples.map {
                        HrSample(
                            id = "${it.seriesHcId}@${it.timeEpochMs}",
                            origin = it.originPackage,
                            time = Instant.ofEpochMilli(it.timeEpochMs),
                        )
                    },
                )
            // The deduplicator works on ids; the store needs the pair, so map back per sample.
            val duplicatesBySample =
                samples.filter { "${it.seriesHcId}@${it.timeEpochMs}" in duplicateIds }
            duplicatesBySample.groupBy { it.seriesHcId }.forEach { (seriesId, rows) ->
                rows
                    .map { it.timeEpochMs }
                    .chunked(com.ruizurraca.healthmanager.core.domain.DomainConstants.IN_CLAUSE_CHUNK)
                    .forEach { heartRateDao.markDuplicateSamples(seriesId, it) }
            }
            // The summary counts survivors only: the duplicates are filtered by id here, before the
            // flags are even read back, so a mark that failed would not silently inflate the mean.
            val survivors = samples.filterNot { "${it.seriesHcId}@${it.timeEpochMs}" in duplicateIds }
            writeSummaries(days, survivors.map { it.localDate to it.bpm })
        }
    }

    /**
     * The per-bucket winners for a day whose detail retention already condensed.
     *
     * The winner is chosen **for each bucket start** among the origins that have that bucket, never
     * once for the whole day: a globally preferred origin that recorded nothing in a bucket would
     * otherwise have that bucket filled from the second origin, inventing a reading. Equal ranks are
     * broken by the origin name so two runs cannot disagree.
     */
    private suspend fun bucketSummary(
        day: LocalDate,
        ranks: Map<String, Int>,
    ): HeartRateSummary? {
        // One implementation of the rule (SC-57): the retention path and the chart card share it.
        val winners =
            com.ruizurraca.healthmanager.core.domain.metrics.PreferredBucketSelection.pick(
                heartRateDao.retainedBucketsOn(day).map {
                    com.ruizurraca.healthmanager.core.domain.metrics.PreferredBucket(
                        originPackage = it.originPackage,
                        bucketStart = java.time.Instant.ofEpochMilli(it.bucketStartEpochMs),
                        minBpm = it.minBpm,
                        bpmSum = it.bpmSum,
                        avgBpm = it.avgBpm,
                        maxBpm = it.maxBpm,
                        samplesCount = it.samplesCount,
                    )
                },
                ranks,
            )
        val count = winners.sumOf { it.samplesCount }.toLong()
        return if (count == 0L) {
            null
        } else {
            val sum = winners.sumOf { it.bpmSum }
            HeartRateSummary(
                minBpm = winners.minOf { it.minBpm },
                avgBpm = ((2 * sum + count) / (2 * count)).toInt(),
                maxBpm = winners.maxOf { it.maxBpm },
                samplesCount = count.toInt(),
            )
        }
    }

    /**
     * The day's resting value: the mean of every resting reading stored for it, half-up (ADR-027).
     *
     * The mean, not the latest reading, is the rule the owner chose: a single reading moves by several
     * beats with posture and caffeine, while a day of readings answers for the day. Same integer
     * arithmetic as [HeartRateSummary] so two half-up values can never disagree.
     */
    private suspend fun restingMean(day: LocalDate): Int? {
        val bpms = restingHeartRateDao.bpmsOn(day)
        if (bpms.isEmpty()) return null
        val sum = bpms.sumOf { it.toLong() }
        val n = bpms.size.toLong()
        return (((2 * sum + n) / (2 * n)).toInt()).takeIf { it > 0 }
    }

    private suspend fun writeSummaries(
        days: Set<LocalDate>,
        samples: List<Pair<LocalDate, Int>>,
    ) {
        val byDay = samples.groupBy({ it.first }, { it.second })
        // Rank comes from the persisted order; an unlisted origin sorts last, and the origin name
        // breaks any tie so two runs cannot disagree.
        val ranks = sourcePriorityDao.ordered(HealthDataType.HEART_RATE.name).withIndex().associate { (i, o) -> o to i }
        val rows =
            days.mapNotNull { day ->
                val detail = HeartRateSummary.of(byDay[day].orEmpty())
                // Detail wins when it exists; buckets are the only source once retention ran.
                val summary = detail ?: bucketSummary(day, ranks)
                val resting = restingMean(day)
                // A day is content when it has samples or a resting reading; neither is not zero.
                if (summary == null && resting == null) {
                    null
                } else {
                    DailyHeartRateEntity(
                        localDate = day,
                        minBpm = summary?.minBpm,
                        avgBpm = summary?.avgBpm,
                        maxBpm = summary?.maxBpm,
                        restingBpm = resting,
                        samplesCount = summary?.samplesCount ?: 0,
                        computedAtEpochMs = clock.millis(),
                    )
                }
            }
        if (rows.isNotEmpty()) heartRateDao.upsertDaily(rows)
        val empty = days - rows.map { it.localDate }.toSet()
        if (empty.isNotEmpty()) heartRateDao.deleteDaily(empty.toList())
    }
}
