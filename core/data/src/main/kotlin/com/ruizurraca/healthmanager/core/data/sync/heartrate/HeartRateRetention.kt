package com.ruizurraca.healthmanager.core.data.sync.heartrate

import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.database.dao.HeartRateRetentionDao
import com.ruizurraca.healthmanager.core.database.entity.HeartRateBucketEntity
import com.ruizurraca.healthmanager.core.domain.DomainConstants
import java.time.Clock
import java.time.Instant
import java.time.LocalDate

/**
 * Condenses heart-rate detail older than the retention window into 5-minute buckets, one
 * transaction per local date. A failure on date 2 leaves date 1 committed: the next run resumes from
 * the remaining eligible samples, so a partial run is always safe.
 */
class HeartRateRetention(
    private val heartRateDao: HeartRateRetentionDao,
    private val transactionRunner: TransactionRunner,
    private val clock: Clock,
    private val zone: () -> java.time.ZoneId,
) {
    /**
     * Returns the number of dates processed.
     *
     * Only whole days are condensed. The cutoff is an instant, so the day it falls on is half detail
     * and half bucket; condensing it would leave the day with buckets only after the day resolver
     * already used its detail, and a later run would merge the same samples again. Dates come from a
     * `DISTINCT` query, so a year of samples is not loaded just to learn which days exist.
     *
     * "Whole day" is the device's day, not UTC's: in `America/Los_Angeles` the cutoff at 02:00Z falls
     * at 18:00 of the previous local day, and a UTC cutoff condensed a day that had not ended.
     */
    suspend fun run(): Int {
        val cutoff = clock.instant().minus(DomainConstants.HR_DETAIL_RETENTION)
        val lastWholeDay = cutoff.atZone(zone()).toLocalDate().minusDays(1)
        val dates =
            heartRateDao
                .eligibleDates(cutoff.toEpochMilli())
                .filter { it <= lastWholeDay }
                .sorted()
        dates.forEach { date -> condense(date, cutoff) }
        return dates.size
    }

    private suspend fun condense(
        date: LocalDate,
        cutoff: Instant,
    ) {
        transactionRunner.run {
            // Re-read inside the transaction: an outer snapshot could be stale by the time we write.
            val samples = heartRateDao.eligibleSamplesOn(date, cutoff.toEpochMilli())
            if (samples.isEmpty()) return@run
            val buckets =
                samples
                    .filterNot { it.isDuplicate }
                    .groupBy { it.originPackage to BucketMerge.bucketStartFor(it.timeEpochMs, BUCKET_MS) }
                    .map { (key, rows) ->
                        val (origin, start) = key
                        val merged =
                            BucketMerge.of(rows.map { it.bpm }, origin, start)
                        val existing = heartRateDao.bucket(origin, start)?.toRetained()
                        merged to BucketMerge.merge(existing ?: merged, if (existing == null) null else merged)
                    }
            buckets.forEach { (_, merged) ->
                heartRateDao.insertBuckets(
                    listOf(
                        HeartRateBucketEntity(
                            originPackage = merged.origin,
                            bucketStartEpochMs = merged.bucketStartEpochMs,
                            localDate = date,
                            minBpm = merged.minBpm,
                            bpmSum = merged.bpmSum,
                            avgBpm = merged.avgBpm,
                            maxBpm = merged.maxBpm,
                            samplesCount = merged.samplesCount,
                        ),
                    ),
                )
            }
            // Duplicates are deleted without being bucketed: they were never part of a real series.
            heartRateDao.deleteSamplesOn(date, cutoff.toEpochMilli())
        }
    }

    private fun HeartRateBucketEntity.toRetained() =
        RetainedBucket(
            origin = originPackage,
            bucketStartEpochMs = bucketStartEpochMs,
            minBpm = minBpm,
            maxBpm = maxBpm,
            bpmSum = bpmSum,
            samplesCount = samplesCount,
            avgBpm = avgBpm,
        )

    private companion object {
        val BUCKET_MS: Long = DomainConstants.HR_BUCKET.toMillis()
    }
}
