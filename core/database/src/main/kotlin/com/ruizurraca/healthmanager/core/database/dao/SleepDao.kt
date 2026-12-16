package com.ruizurraca.healthmanager.core.database.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.ruizurraca.healthmanager.core.database.entity.SleepSessionEntity
import com.ruizurraca.healthmanager.core.database.entity.SleepSessionWithStages
import com.ruizurraca.healthmanager.core.database.entity.SleepStageEntity
import com.ruizurraca.healthmanager.core.database.model.RecordDates
import com.ruizurraca.healthmanager.core.database.model.RecordVersion
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface SleepDao {
    @Transaction
    @Query(
        "SELECT * FROM sleep_session WHERE wake_date BETWEEN :from AND :to " +
            "AND duplicate_of IS NULL ORDER BY start_epoch_ms",
    )
    fun observeSessionsWithStages(
        from: LocalDate,
        to: LocalDate,
    ): Flow<List<SleepSessionWithStages>>

    @Query(
        "SELECT hc_id, last_modified_epoch_ms, wake_date AS local_date_start, wake_date AS local_date_end " +
            "FROM sleep_session WHERE hc_id IN (:ids)",
    )
    suspend fun findVersions(ids: List<String>): List<RecordVersion>

    @Upsert
    suspend fun upsertSessions(sessions: List<SleepSessionEntity>)

    @Query(
        "SELECT hc_id, wake_date AS local_date_start, wake_date AS local_date_end " +
            "FROM sleep_session WHERE hc_id IN (:ids)",
    )
    suspend fun findDates(ids: List<String>): List<RecordDates>

    @Query("DELETE FROM sleep_session WHERE hc_id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("DELETE FROM sleep_stage WHERE session_hc_id = :sessionId")
    suspend fun deleteStages(sessionId: String)

    @Upsert
    suspend fun insertStages(stages: List<SleepStageEntity>)

    @Query("UPDATE sleep_session SET duplicate_of = NULL WHERE hc_id IN (:ids)")
    suspend fun clearDuplicates(ids: List<String>)

    @Query("UPDATE sleep_session SET duplicate_of = :winner WHERE hc_id = :id")
    suspend fun markDuplicate(
        id: String,
        winner: String,
    )

    @Query("SELECT hc_id FROM sleep_session WHERE wake_date IN (:dates) AND duplicate_of IS NULL")
    suspend fun idsOnDates(dates: List<LocalDate>): List<String>

    @Query("SELECT COUNT(*) FROM sleep_session")
    suspend fun countSessions(): Int

    @Query("SELECT * FROM sleep_stage WHERE session_hc_id = :sessionId ORDER BY start_epoch_ms")
    suspend fun stages(sessionId: String): List<SleepStageEntity>

    /** Ids whose session overlaps the resync window, for orphan reconciliation. */
    @Query(
        "SELECT hc_id FROM sleep_session " +
            "WHERE start_epoch_ms < :windowEndEpochMs AND end_epoch_ms > :windowStartEpochMs",
    )
    suspend fun idsInWindow(
        windowStartEpochMs: Long,
        windowEndEpochMs: Long,
    ): List<String>
}
