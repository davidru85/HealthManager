package com.ruizurraca.healthmanager.core.database.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.ruizurraca.healthmanager.core.database.entity.DailyStepsEntity
import com.ruizurraca.healthmanager.core.database.entity.StepsRecordEntity
import com.ruizurraca.healthmanager.core.database.model.RecordDates
import com.ruizurraca.healthmanager.core.database.model.RecordVersion
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface StepsDao {
    @Query("SELECT * FROM daily_steps WHERE local_date BETWEEN :from AND :to ORDER BY local_date")
    fun observeDaily(
        from: LocalDate,
        to: LocalDate,
    ): Flow<List<DailyStepsEntity>>

    @Query("SELECT * FROM daily_steps WHERE local_date = :date LIMIT 1")
    fun observeDay(date: LocalDate): Flow<DailyStepsEntity?>

    @Query(
        "SELECT hc_id, last_modified_epoch_ms, local_date_start, local_date_end " +
            "FROM steps_record WHERE hc_id IN (:ids)",
    )
    suspend fun findVersions(ids: List<String>): List<RecordVersion>

    @Upsert
    suspend fun upsertRecords(records: List<StepsRecordEntity>)

    @Query("DELETE FROM steps_record WHERE hc_id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Upsert
    suspend fun upsertDaily(days: List<DailyStepsEntity>)

    @Query("DELETE FROM daily_steps WHERE local_date IN (:dates)")
    suspend fun deleteDaily(dates: List<LocalDate>)

    /**
     * Ids a resync may treat as orphans: those **contained** in the window, whose start and end the
     * re-read both covered. Overlap is not enough. A record that began before `windowStart` was
     * never re-read — the platform is only specified to return records inside the range, not
     * intervals that start outside it — so deleting it would erase history on every resync (QA-017).
     */
    @Query(
        "SELECT hc_id FROM steps_record " +
            "WHERE start_epoch_ms >= :windowStartEpochMs AND end_epoch_ms <= :windowEndEpochMs",
    )
    suspend fun idsInWindow(
        windowStartEpochMs: Long,
        windowEndEpochMs: Long,
    ): List<String>

    @Query("SELECT hc_id, local_date_start, local_date_end FROM steps_record WHERE hc_id IN (:ids)")
    suspend fun findDates(ids: List<String>): List<RecordDates>

    @Query("SELECT COUNT(*) FROM steps_record")
    suspend fun countRecords(): Int

    @Query("SELECT COUNT(*) FROM daily_steps WHERE local_date BETWEEN :from AND :to")
    suspend fun countDaily(
        from: LocalDate,
        to: LocalDate,
    ): Int

    /** Ids whose epoch range overlaps the window, for orphan reconciliation. */
    @Query(
        "SELECT hc_id AS id, start_epoch_ms AS start_epoch_ms, end_epoch_ms AS end_epoch_ms " +
            "FROM steps_record WHERE start_epoch_ms < :windowEnd AND end_epoch_ms > :windowStart",
    )
    suspend fun spans(
        windowStart: Long,
        windowEnd: Long,
    ): List<StepsSpanRow>

    @Query("SELECT DISTINCT local_date_start FROM steps_record WHERE hc_id IN (:ids)")
    suspend fun datesOf(ids: List<String>): List<LocalDate>
}
