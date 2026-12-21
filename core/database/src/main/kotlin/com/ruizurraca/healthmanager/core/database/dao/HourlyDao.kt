package com.ruizurraca.healthmanager.core.database.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.ruizurraca.healthmanager.core.database.entity.HourlyCaloriesEntity
import com.ruizurraca.healthmanager.core.database.entity.HourlyStepsEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * The hourly tables (ADR-024). Reads are always date-ranged: no screen lists more than a year of hours.
 *
 * Upserts are keyed by the bucket's start instant (ADR-024 amended), so a recomputed day replaces its
 * buckets rather than duplicating them, and a DST day keeps both of its 02:00 buckets. Reads are ordered
 * by that instant, never by the wall-clock hour, because ordering by hour is ambiguous twice a year.
 * Deletes stay scoped to whole dates, which is the unit a dirty day or a wipe works in.
 */
@Dao
interface HourlyDao {
    @Query("SELECT * FROM hourly_steps WHERE local_date BETWEEN :from AND :to ORDER BY bucket_start_epoch_ms")
    fun observeSteps(
        from: LocalDate,
        to: LocalDate,
    ): Flow<List<HourlyStepsEntity>>

    @Query("SELECT * FROM hourly_calories WHERE local_date BETWEEN :from AND :to ORDER BY bucket_start_epoch_ms")
    fun observeCalories(
        from: LocalDate,
        to: LocalDate,
    ): Flow<List<HourlyCaloriesEntity>>

    @Query("SELECT * FROM hourly_steps WHERE local_date = :date ORDER BY bucket_start_epoch_ms")
    fun observeStepsOn(date: LocalDate): Flow<List<HourlyStepsEntity>>

    @Query("SELECT * FROM hourly_calories WHERE local_date = :date ORDER BY bucket_start_epoch_ms")
    fun observeCaloriesOn(date: LocalDate): Flow<List<HourlyCaloriesEntity>>

    @Upsert
    suspend fun upsertSteps(rows: List<HourlyStepsEntity>)

    @Upsert
    suspend fun upsertCalories(rows: List<HourlyCaloriesEntity>)

    @Query("DELETE FROM hourly_steps WHERE local_date IN (:dates)")
    suspend fun deleteSteps(dates: List<LocalDate>)

    @Query("DELETE FROM hourly_calories WHERE local_date IN (:dates)")
    suspend fun deleteCalories(dates: List<LocalDate>)

    @Query("SELECT COUNT(*) FROM hourly_steps")
    suspend fun countSteps(): Int

    @Query("SELECT COUNT(*) FROM hourly_calories")
    suspend fun countCalories(): Int
}
