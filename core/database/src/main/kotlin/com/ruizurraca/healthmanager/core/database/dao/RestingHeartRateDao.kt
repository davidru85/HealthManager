package com.ruizurraca.healthmanager.core.database.dao

import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.ruizurraca.healthmanager.core.database.entity.RestingHeartRateEntity
import java.time.LocalDate

/** The stored version of one resting reading, for the out-of-order check in the applier (P5-14). */
data class RestingVersion(
    @ColumnInfo("hc_id") val hcId: String,
    @ColumnInfo("last_modified_epoch_ms") val lastModifiedEpochMs: Long,
)

/**
 * Resting heart rate: one row per reading, no series and no samples, so it has its own DAO rather
 * than growing the already large [HeartRateDao]. A day's value is the mean of its readings (ADR-027).
 */
@Dao
interface RestingHeartRateDao {
    @Upsert
    suspend fun upsert(records: List<RestingHeartRateEntity>)

    /** The local dates the given ids belong to, read before the rows go: a deletion carries only ids. */
    @Query("SELECT local_date FROM resting_heart_rate_record WHERE hc_id IN (:ids)")
    suspend fun dates(ids: List<String>): List<LocalDate>

    @Query("DELETE FROM resting_heart_rate_record WHERE hc_id IN (:ids)")
    suspend fun delete(ids: List<String>)

    /** Stored `last_modified` per id, so an out-of-order page cannot overwrite newer data. */
    @Query("SELECT hc_id, last_modified_epoch_ms FROM resting_heart_rate_record WHERE hc_id IN (:ids)")
    suspend fun versions(ids: List<String>): List<RestingVersion>

    /** The bpms of one day's readings; their mean is the day's value. */
    @Query("SELECT bpm FROM resting_heart_rate_record WHERE local_date = :date")
    suspend fun bpmsOn(date: LocalDate): List<Int>
}
