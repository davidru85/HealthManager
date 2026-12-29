package com.ruizurraca.healthmanager.core.database.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.ruizurraca.healthmanager.core.database.entity.HeartRateBucketEntity
import java.time.LocalDate

/** The retention pass's queries, kept apart from the read path: 22 methods in one DAO is too many. */
@Dao
interface HeartRateRetentionDao {
    @Query(
        "SELECT s.time_epoch_ms AS timeEpochMs, s.local_date AS localDate, s.bpm AS bpm, " +
            "s.is_duplicate AS isDuplicate, r.origin_package AS originPackage " +
            "FROM heart_rate_sample s JOIN heart_rate_series r ON r.hc_id = s.series_hc_id " +
            "WHERE s.time_epoch_ms < :cutoffEpochMs ORDER BY s.local_date, r.origin_package, s.time_epoch_ms",
    )
    suspend fun eligibleSamples(cutoffEpochMs: Long): List<RetentionSample>

    @Query(
        "SELECT s.time_epoch_ms AS timeEpochMs, s.local_date AS localDate, s.bpm AS bpm, " +
            "s.is_duplicate AS isDuplicate, r.origin_package AS originPackage " +
            "FROM heart_rate_sample s JOIN heart_rate_series r ON r.hc_id = s.series_hc_id " +
            "WHERE s.local_date = :date AND s.time_epoch_ms < :cutoffEpochMs",
    )
    suspend fun eligibleSamplesOn(
        date: LocalDate,
        cutoffEpochMs: Long,
    ): List<RetentionSample>

    /** The dates that have detail older than the cutoff; only those can be condensed. */
    @Query("SELECT DISTINCT local_date FROM heart_rate_sample WHERE time_epoch_ms < :cutoffEpochMs")
    suspend fun eligibleDates(cutoffEpochMs: Long): List<LocalDate>

    /** Bucket count, used by the retention tests to prove the detail was condensed. */
    @Query("SELECT COUNT(*) FROM heart_rate_bucket")
    suspend fun countBuckets(): Int

    /** Series count, used to prove where the chunk boundary of ADR-033 fell. */
    @Query("SELECT COUNT(*) FROM heart_rate_series")
    suspend fun countSeries(): Int

    /** Whether a day was already condensed; re-merging an old sample would double count it. */
    @Query("SELECT COUNT(*) FROM heart_rate_bucket WHERE local_date = :date")
    suspend fun countBucketsOn(date: LocalDate): Int

    @Query("SELECT * FROM heart_rate_bucket WHERE origin_package = :origin AND bucket_start_epoch_ms = :start")
    suspend fun bucket(
        origin: String,
        start: Long,
    ): HeartRateBucketEntity?

    @Query("DELETE FROM heart_rate_sample WHERE local_date = :date AND time_epoch_ms < :cutoffEpochMs")
    suspend fun deleteSamplesOn(
        date: LocalDate,
        cutoffEpochMs: Long,
    )

    @Query("DELETE FROM heart_rate_sample WHERE time_epoch_ms < :epochMs")
    suspend fun deleteSamplesOlderThan(epochMs: Long)

    @Query("SELECT * FROM heart_rate_bucket WHERE local_date = :date ORDER BY bucket_start_epoch_ms")
    suspend fun bucketsOn(date: LocalDate): List<HeartRateBucketEntity>

    @Upsert
    suspend fun insertBuckets(buckets: List<HeartRateBucketEntity>)

    @Query("SELECT * FROM heart_rate_bucket WHERE local_date < :fromDate ORDER BY bucket_start_epoch_ms")
    suspend fun bucketsOlderThan(fromDate: LocalDate): List<HeartRateBucketEntity>
}
