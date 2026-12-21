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
import com.ruizurraca.healthmanager.core.database.model.RecordVersion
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

    @Query("DELETE FROM heart_rate_series WHERE hc_id IN (:ids)")
    suspend fun deleteSeries(ids: List<String>)

    /** Series ids whose span overlaps the resync window, for orphan reconciliation. */
    @Query(
        "SELECT hc_id FROM heart_rate_series " +
            "WHERE start_epoch_ms < :windowEndEpochMs AND end_epoch_ms > :windowStartEpochMs",
    )
    suspend fun seriesIdsInWindow(
        windowStartEpochMs: Long,
        windowEndEpochMs: Long,
    ): List<String>

    @Query(
        "SELECT hc_id, last_modified_epoch_ms, local_date_start, local_date_end " +
            "FROM heart_rate_series WHERE hc_id IN (:ids)",
    )
    suspend fun findSeriesVersions(ids: List<String>): List<RecordVersion>

    /** The days a series occupied, read before deleting it: a deletion carries only the id. */
    @Query(
        "SELECT local_date FROM heart_rate_sample WHERE series_hc_id = :seriesId " +
            "UNION SELECT local_date_start FROM heart_rate_series WHERE hc_id = :seriesId " +
            "UNION SELECT local_date_end FROM heart_rate_series WHERE hc_id = :seriesId",
    )
    suspend fun seriesDates(seriesId: String): List<LocalDate>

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

    @Query(
        "SELECT hc_id, local_date_start, local_date_end FROM heart_rate_series WHERE hc_id IN (:ids)",
    )
    suspend fun findDates(ids: List<String>): List<RecordDates>

    // Condensed days have buckets and no samples; a priority change has to reach them too.
    @Query(
        "SELECT DISTINCT local_date FROM heart_rate_sample " +
            "UNION SELECT DISTINCT local_date FROM heart_rate_bucket ORDER BY local_date",
    )
    suspend fun distinctDates(): List<LocalDate>

    @Query("SELECT COUNT(*) FROM heart_rate_sample")
    suspend fun countSamples(): Int

    @Query("SELECT * FROM daily_heart_rate WHERE local_date IN (:dates)")
    suspend fun dailySnapshot(dates: List<LocalDate>): List<DailyHeartRateEntity>

    /** Retained buckets for one local date, for the historical summary. */
    @Query("SELECT * FROM heart_rate_bucket WHERE local_date = :date")
    suspend fun retainedBucketsOn(
        date: LocalDate,
    ): List<com.ruizurraca.healthmanager.core.database.entity.HeartRateBucketEntity>
}
