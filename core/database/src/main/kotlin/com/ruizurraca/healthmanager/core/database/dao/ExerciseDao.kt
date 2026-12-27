package com.ruizurraca.healthmanager.core.database.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.ruizurraca.healthmanager.core.database.entity.ExerciseSessionEntity
import com.ruizurraca.healthmanager.core.database.model.RecordDates
import com.ruizurraca.healthmanager.core.database.model.RecordVersion
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface ExerciseDao {
    @Query(
        "SELECT * FROM exercise_session WHERE local_date_start BETWEEN :from AND :to " +
            "AND duplicate_of IS NULL ORDER BY start_epoch_ms",
    )
    fun observeSessions(
        from: LocalDate,
        to: LocalDate,
    ): Flow<List<ExerciseSessionEntity>>

    @Query("SELECT * FROM exercise_session WHERE hc_id = :id AND duplicate_of IS NULL")
    fun observeSession(id: String): kotlinx.coroutines.flow.Flow<ExerciseSessionEntity?>

    @Query(
        "SELECT hc_id, last_modified_epoch_ms, local_date_start, local_date_end " +
            "FROM exercise_session WHERE hc_id IN (:ids)",
    )
    suspend fun findVersions(ids: List<String>): List<RecordVersion>

    @Upsert
    suspend fun upsertSessions(sessions: List<ExerciseSessionEntity>)

    @Query("DELETE FROM exercise_session WHERE hc_id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("UPDATE exercise_session SET duplicate_of = NULL WHERE hc_id IN (:ids)")
    suspend fun clearDuplicates(ids: List<String>)

    @Query("UPDATE exercise_session SET duplicate_of = :winner WHERE hc_id = :id")
    suspend fun markDuplicate(
        id: String,
        winner: String,
    )

    /** Contained in the window, not merely overlapping it: see `StepsDao.idsInWindow` (QA-017). */
    @Query(
        "SELECT hc_id FROM exercise_session " +
            "WHERE start_epoch_ms >= :windowStartEpochMs AND end_epoch_ms <= :windowEndEpochMs",
    )
    suspend fun idsInWindow(
        windowStartEpochMs: Long,
        windowEndEpochMs: Long,
    ): List<String>

    @Query("SELECT hc_id, local_date_start, local_date_end FROM exercise_session WHERE hc_id IN (:ids)")
    suspend fun findDates(ids: List<String>): List<RecordDates>

    @Query(
        "SELECT hc_id, start_epoch_ms, end_epoch_ms, origin_package, exercise_type FROM exercise_session " +
            "WHERE local_date_start IN (:dates) OR local_date_end IN (:dates)",
    )
    suspend fun candidatesForDates(dates: List<LocalDate>): List<ExerciseCandidate>

    @Query("SELECT DISTINCT local_date_start FROM exercise_session ORDER BY local_date_start")
    suspend fun distinctDates(): List<LocalDate>

    @Query("SELECT COUNT(*) FROM exercise_session")
    suspend fun countRecords(): Int

    @Query("SELECT duplicate_of FROM exercise_session WHERE hc_id = :id")
    suspend fun duplicateOf(id: String): String?
}

data class ExerciseCandidate(
    @androidx.room3.ColumnInfo("hc_id") val hcId: String,
    @androidx.room3.ColumnInfo("start_epoch_ms") val startEpochMs: Long,
    @androidx.room3.ColumnInfo("end_epoch_ms") val endEpochMs: Long,
    @androidx.room3.ColumnInfo("origin_package") val originPackage: String,
    @androidx.room3.ColumnInfo("exercise_type") val exerciseType: Int,
)
