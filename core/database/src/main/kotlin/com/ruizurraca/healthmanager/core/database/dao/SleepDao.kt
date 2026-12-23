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

/** The four columns the overlap deduplicator needs; a full entity would drag its stages along. */
data class SleepCandidate(
    @androidx.room3.ColumnInfo("hc_id") val hcId: String,
    @androidx.room3.ColumnInfo("start_epoch_ms") val startEpochMs: Long,
    @androidx.room3.ColumnInfo("end_epoch_ms") val endEpochMs: Long,
    @androidx.room3.ColumnInfo("origin_package") val originPackage: String,
)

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

    /** The winner one session points at, or null when it is not a duplicate. */
    @Query("SELECT duplicate_of FROM sleep_session WHERE hc_id = :id")
    suspend fun duplicateOf(id: String): String?

    @Query("SELECT hc_id FROM sleep_session WHERE wake_date IN (:dates) AND duplicate_of IS NULL")
    suspend fun idsOnDates(dates: List<LocalDate>): List<String>

    @Query(
        "SELECT hc_id, start_epoch_ms, end_epoch_ms, origin_package FROM sleep_session " +
            "WHERE wake_date IN (:dates)",
    )
    suspend fun candidatesForDates(dates: List<LocalDate>): List<SleepCandidate>

    /** The wake date of one session, so the detail can read exactly the days it needs. */
    @Query("SELECT wake_date FROM sleep_session WHERE hc_id = :id")
    fun observeWakeDate(id: String): Flow<LocalDate?>

    @Query("SELECT DISTINCT wake_date FROM sleep_session ORDER BY wake_date")
    suspend fun distinctDates(): List<LocalDate>

    @Query("SELECT COUNT(*) FROM sleep_session")
    suspend fun countSessions(): Int

    @Query("SELECT * FROM sleep_stage WHERE session_hc_id = :sessionId ORDER BY start_epoch_ms")
    suspend fun stages(sessionId: String): List<SleepStageEntity>

    /** Session ids contained in the resync window, for orphan reconciliation (QA-017). */
    @Query(
        "SELECT hc_id FROM sleep_session " +
            "WHERE start_epoch_ms >= :windowStartEpochMs AND end_epoch_ms <= :windowEndEpochMs",
    )
    suspend fun idsInWindow(
        windowStartEpochMs: Long,
        windowEndEpochMs: Long,
    ): List<String>
}
