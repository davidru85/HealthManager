package com.ruizurraca.healthmanager.core.database.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.ruizurraca.healthmanager.core.database.entity.CaloriesRecordEntity
import com.ruizurraca.healthmanager.core.database.entity.DailyCaloriesEntity
import com.ruizurraca.healthmanager.core.database.model.RecordDates
import com.ruizurraca.healthmanager.core.database.model.RecordVersion
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface CaloriesDao {
    @Query("SELECT * FROM daily_calories WHERE local_date BETWEEN :from AND :to ORDER BY local_date")
    fun observeDaily(
        from: LocalDate,
        to: LocalDate,
    ): Flow<List<DailyCaloriesEntity>>

    @Query(
        "SELECT hc_id, last_modified_epoch_ms, local_date_start, local_date_end " +
            "FROM calories_record WHERE hc_id IN (:ids)",
    )
    suspend fun findVersions(ids: List<String>): List<RecordVersion>

    @Upsert
    suspend fun upsertRecords(records: List<CaloriesRecordEntity>)

    @Query("DELETE FROM calories_record WHERE hc_id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Upsert
    suspend fun upsertDaily(days: List<DailyCaloriesEntity>)

    @Query("DELETE FROM daily_calories WHERE local_date IN (:dates)")
    suspend fun deleteDaily(dates: List<LocalDate>)

    /** Contained in the window, not merely overlapping it: see `StepsDao.idsInWindow` (QA-017). */
    @Query(
        "SELECT hc_id FROM calories_record " +
            "WHERE start_epoch_ms >= :windowStartEpochMs AND end_epoch_ms <= :windowEndEpochMs",
    )
    suspend fun idsInWindow(
        windowStartEpochMs: Long,
        windowEndEpochMs: Long,
    ): List<String>

    @Query("SELECT hc_id FROM calories_record WHERE kind = :kind")
    suspend fun idsOfKind(kind: String): List<String>

    @Query("SELECT hc_id, local_date_start, local_date_end FROM calories_record WHERE hc_id IN (:ids)")
    suspend fun findDates(ids: List<String>): List<RecordDates>

    @Query("SELECT COUNT(*) FROM calories_record")
    suspend fun countRecords(): Int

    @Query("SELECT * FROM daily_calories WHERE local_date IN (:dates)")
    suspend fun observeDailySnapshot(dates: List<LocalDate>): List<DailyCaloriesEntity>
}
