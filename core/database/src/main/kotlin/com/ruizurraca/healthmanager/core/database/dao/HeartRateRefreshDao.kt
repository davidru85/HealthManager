package com.ruizurraca.healthmanager.core.database.dao

import androidx.room3.Dao
import androidx.room3.Query
import java.time.LocalDate

/**
 * The writes of the condensed-day refresh (P16-11): a day that is read again replaces its buckets and
 * its samples as a block. Queries only; the exported schema does not change.
 */
@Dao
interface HeartRateRefreshDao {
    @Query("DELETE FROM heart_rate_bucket WHERE local_date = :date")
    suspend fun deleteBucketsOn(date: LocalDate)

    @Query("DELETE FROM heart_rate_sample WHERE local_date = :date")
    suspend fun deleteSamplesOn(date: LocalDate)
}
