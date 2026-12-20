package com.ruizurraca.healthmanager.core.database.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.ruizurraca.healthmanager.core.database.entity.WeightRecordEntity
import com.ruizurraca.healthmanager.core.database.model.RecordDates
import com.ruizurraca.healthmanager.core.database.model.RecordVersion
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface WeightDao {
    @Query(
        "SELECT * FROM weight_record WHERE local_date BETWEEN :from AND :to AND duplicate_of IS NULL " +
            "ORDER BY time_epoch_ms",
    )
    fun observeEntries(
        from: LocalDate,
        to: LocalDate,
    ): Flow<List<WeightRecordEntity>>

    @Query("SELECT * FROM weight_record WHERE duplicate_of IS NULL ORDER BY time_epoch_ms DESC LIMIT 1")
    fun observeLatest(): Flow<WeightRecordEntity?>

    /** The newest non-duplicate entries, newest first: the trend's "previous" has no day limit. */
    @Query("SELECT * FROM weight_record WHERE duplicate_of IS NULL ORDER BY time_epoch_ms DESC LIMIT :limit")
    fun observeNewest(limit: Int): Flow<List<WeightRecordEntity>>

    @Query("SELECT * FROM weight_record WHERE hc_id = :id AND duplicate_of IS NULL")
    fun observeEntry(id: String): Flow<WeightRecordEntity?>

    /**
     * The newest non-duplicate entry strictly before [timeEpochMs], or null. Strictly: an entry with
     * the same instant is not "previous", and the change is never computed against itself.
     */
    @Query(
        "SELECT * FROM weight_record WHERE duplicate_of IS NULL AND time_epoch_ms < :timeEpochMs " +
            "ORDER BY time_epoch_ms DESC LIMIT 1",
    )
    fun observePreviousBefore(timeEpochMs: Long): Flow<WeightRecordEntity?>

    @Query(
        "SELECT hc_id, last_modified_epoch_ms, local_date AS local_date_start, local_date AS local_date_end " +
            "FROM weight_record WHERE hc_id IN (:ids)",
    )
    suspend fun findVersions(ids: List<String>): List<RecordVersion>

    @Upsert
    suspend fun upsertRecords(records: List<WeightRecordEntity>)

    @Query(
        "SELECT hc_id, local_date AS local_date_start, local_date AS local_date_end " +
            "FROM weight_record WHERE hc_id IN (:ids)",
    )
    suspend fun findDates(ids: List<String>): List<RecordDates>

    @Query("DELETE FROM weight_record WHERE hc_id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("UPDATE weight_record SET duplicate_of = NULL WHERE hc_id IN (:ids)")
    suspend fun clearDuplicates(ids: List<String>)

    @Query("UPDATE weight_record SET duplicate_of = :winner WHERE hc_id = :id")
    suspend fun markDuplicate(
        id: String,
        winner: String,
    )

    @Query("SELECT hc_id FROM weight_record WHERE local_date = :date")
    suspend fun idsOnDate(date: LocalDate): List<String>

    @Query("SELECT DISTINCT local_date FROM weight_record ORDER BY local_date")
    suspend fun distinctDates(): List<LocalDate>

    @Query("SELECT COUNT(*) FROM weight_record")
    suspend fun countRecords(): Int

    @Query("SELECT * FROM weight_record WHERE local_date BETWEEN :from AND :to")
    suspend fun recordsBetween(
        from: LocalDate,
        to: LocalDate,
    ): List<WeightRecordEntity>

    /** Ids whose measurement falls inside the resync window, for orphan reconciliation. */
    @Query(
        "SELECT hc_id FROM weight_record " +
            "WHERE time_epoch_ms >= :windowStartEpochMs AND time_epoch_ms < :windowEndEpochMs",
    )
    suspend fun idsInWindow(
        windowStartEpochMs: Long,
        windowEndEpochMs: Long,
    ): List<String>
}
