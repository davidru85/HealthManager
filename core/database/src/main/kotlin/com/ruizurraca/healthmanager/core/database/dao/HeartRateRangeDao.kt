package com.ruizurraca.healthmanager.core.database.dao

import androidx.room3.Dao
import androidx.room3.Query
import com.ruizurraca.healthmanager.core.database.entity.HeartRateBucketEntity
import kotlinx.coroutines.flow.Flow

/**
 * The read path of an arbitrary interval (P11-15), kept apart so neither `HeartRateDao` nor
 * `HeartRateRetentionDao` grows past detekt's interface threshold. Both queries are plain reads:
 * nothing here writes, deletes or condenses.
 */
@Dao
interface HeartRateRangeDao {
    /** Non-duplicate detail samples in an instant range, with their origin. */
    @Query(
        "SELECT s.series_hc_id AS seriesHcId, s.time_epoch_ms AS timeEpochMs, s.local_date AS localDate, " +
            "s.bpm AS bpm, r.origin_package AS originPackage FROM heart_rate_sample s " +
            "JOIN heart_rate_series r ON r.hc_id = s.series_hc_id " +
            "WHERE s.is_duplicate = 0 AND s.time_epoch_ms >= :fromEpochMs AND s.time_epoch_ms < :toEpochMs " +
            "ORDER BY s.time_epoch_ms",
    )
    fun observeSamplesInRange(
        fromEpochMs: Long,
        toEpochMs: Long,
    ): Flow<List<HeartRateSampleWithOrigin>>

    /** Retained buckets overlapping an instant range, one row per origin and bucket start. */
    @Query(
        "SELECT * FROM heart_rate_bucket WHERE bucket_start_epoch_ms >= :fromEpochMs " +
            "AND bucket_start_epoch_ms < :toEpochMs ORDER BY bucket_start_epoch_ms",
    )
    fun observeBucketsInRange(
        fromEpochMs: Long,
        toEpochMs: Long,
    ): Flow<List<HeartRateBucketEntity>>
}
