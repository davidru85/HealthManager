package com.ruizurraca.healthmanager.core.database.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.ruizurraca.healthmanager.core.database.entity.DailyHeartRateEntity
import com.ruizurraca.healthmanager.core.database.entity.HeartRateBucketEntity
import com.ruizurraca.healthmanager.core.database.entity.HeartRateSampleEntity
import com.ruizurraca.healthmanager.core.database.entity.HeartRateSeriesEntity
import com.ruizurraca.healthmanager.core.database.entity.RestingHeartRateEntity
import com.ruizurraca.healthmanager.core.database.model.RecordDates
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface HeartRateDao {
    @Query("SELECT * FROM daily_heart_rate WHERE local_date BETWEEN :from AND :to ORDER BY local_date")
    fun observeDaily(
        from: LocalDate,
        to: LocalDate,
    ): Flow<List<DailyHeartRateEntity>>

    @Upsert
    suspend fun upsertSeries(series: List<HeartRateSeriesEntity>)

    @Upsert
    suspend fun upsertSamples(samples: List<HeartRateSampleEntity>)

    @Upsert
    suspend fun upsertDaily(days: List<DailyHeartRateEntity>)

    @Query("DELETE FROM daily_heart_rate WHERE local_date IN (:dates)")
    suspend fun deleteDaily(dates: List<LocalDate>)

    @Query("DELETE FROM heart_rate_sample WHERE series_hc_id = :seriesId")
    suspend fun deleteSamples(seriesId: String)

    @Query("SELECT * FROM heart_rate_sample WHERE local_date IN (:dates) AND is_duplicate = 0")
    suspend fun samplesForDates(dates: List<LocalDate>): List<HeartRateSampleEntity>

    @Query(
        "SELECT s.series_hc_id AS seriesHcId, s.time_epoch_ms AS timeEpochMs, s.local_date AS localDate, " +
            "s.bpm AS bpm, r.origin_package AS originPackage FROM heart_rate_sample s " +
            "JOIN heart_rate_series r ON r.hc_id = s.series_hc_id " +
            "WHERE s.local_date IN (:dates)",
    )
    suspend fun samplesWithOrigin(dates: List<LocalDate>): List<HeartRateSampleWithOrigin>

    @Query("UPDATE heart_rate_sample SET is_duplicate = 1 WHERE series_hc_id = :seriesId AND time_epoch_ms IN (:times)")
    suspend fun markDuplicateSamples(
        seriesId: String,
        times: List<Long>,
    )

    @Query("UPDATE heart_rate_sample SET is_duplicate = 0 WHERE local_date IN (:dates)")
    suspend fun clearDuplicateFlags(dates: List<LocalDate>)

    @Query("DELETE FROM heart_rate_sample WHERE time_epoch_ms < :epochMs")
    suspend fun deleteSamplesOlderThan(epochMs: Long)

    @Upsert
    suspend fun insertBuckets(buckets: List<HeartRateBucketEntity>)

    @Query("SELECT * FROM heart_rate_bucket WHERE local_date < :fromDate")
    suspend fun bucketsOlderThan(fromDate: LocalDate): List<HeartRateBucketEntity>

    @Query(
        "SELECT hc_id, local_date_start, local_date_end FROM heart_rate_series WHERE hc_id IN (:ids)",
    )
    suspend fun findDates(ids: List<String>): List<RecordDates>

    @Query("SELECT COUNT(*) FROM heart_rate_sample")
    suspend fun countSamples(): Int

    @Query("SELECT * FROM daily_heart_rate WHERE local_date IN (:dates)")
    suspend fun dailySnapshot(dates: List<LocalDate>): List<DailyHeartRateEntity>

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

    @Query("SELECT * FROM heart_rate_bucket WHERE local_date = :date ORDER BY bucket_start_epoch_ms")
    suspend fun bucketsOn(date: LocalDate): List<HeartRateBucketEntity>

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

    @Query("SELECT COUNT(*) FROM heart_rate_bucket")
    suspend fun countBuckets(): Int
}
