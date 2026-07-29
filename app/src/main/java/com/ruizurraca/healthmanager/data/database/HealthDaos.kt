package com.ruizurraca.healthmanager.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
interface StepsDao {
    @Query("SELECT * FROM steps_records ORDER BY startTime DESC")
    fun getStepsFlow(): Flow<List<StepsEntity>>

    // Overlap semantics, not containment: `endTime <= :end` silently dropped any record
    // straddling the window edge, which is exactly the midnight case every caller cares about.
    @Query("SELECT * FROM steps_records WHERE endTime > :start AND startTime < :end")
    suspend fun getSteps(start: Instant, end: Instant): List<StepsEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSteps(records: List<StepsEntity>)

    @Query("DELETE FROM steps_records WHERE id IN (:ids)")
    suspend fun deleteSteps(ids: List<String>)
}

@Dao
interface WeightDao {
    @Query("SELECT * FROM weight_records ORDER BY time DESC")
    fun getWeightFlow(): Flow<List<WeightEntity>>

    @Query("SELECT * FROM weight_records WHERE time >= :start AND time <= :end")
    suspend fun getWeight(start: Instant, end: Instant): List<WeightEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeight(records: List<WeightEntity>)

    @Query("DELETE FROM weight_records WHERE id IN (:ids)")
    suspend fun deleteWeight(ids: List<String>)
}

@Dao
interface BodyFatDao {
    @Query("SELECT * FROM body_fat_records ORDER BY time DESC")
    fun getBodyFatFlow(): Flow<List<BodyFatEntity>>

    @Query("SELECT * FROM body_fat_records WHERE time >= :start AND time <= :end")
    suspend fun getBodyFat(start: Instant, end: Instant): List<BodyFatEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBodyFat(records: List<BodyFatEntity>)

    @Query("DELETE FROM body_fat_records WHERE id IN (:ids)")
    suspend fun deleteBodyFat(ids: List<String>)
}

@Dao
interface SleepDao {
    @Query("SELECT * FROM sleep_sessions ORDER BY startTime DESC")
    fun getSleepFlow(): Flow<List<SleepEntity>>

    @Query("SELECT * FROM sleep_sessions WHERE startTime >= :start AND endTime <= :end")
    suspend fun getSleep(start: Instant, end: Instant): List<SleepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSleep(records: List<SleepEntity>)

    @Query("DELETE FROM sleep_sessions WHERE id IN (:ids)")
    suspend fun deleteSleep(ids: List<String>)
}

@Dao
interface HeartRateDao {
    @Query("SELECT * FROM heart_rate_records ORDER BY startTime DESC")
    fun getHeartRateFlow(): Flow<List<HeartRateEntity>>

    // Overlap (not containment) so records straddling the window edge — a series that
    // starts before a sleep session or ends after a workout — still come back; callers
    // narrow down to the samples they need.
    @Query("SELECT * FROM heart_rate_records WHERE endTime > :start AND startTime < :end")
    fun getHeartRate(start: Instant, end: Instant): List<HeartRateEntity>

    @Query("SELECT * FROM heart_rate_records WHERE endTime > :start AND startTime < :end")
    fun getHeartRateFlow(start: Instant, end: Instant): Flow<List<HeartRateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHeartRate(records: List<HeartRateEntity>)

    @Query("DELETE FROM heart_rate_records WHERE id IN (:ids)")
    suspend fun deleteHeartRate(ids: List<String>)
}

@Dao
interface CaloriesDao {
    @Query("SELECT * FROM calories_records ORDER BY startTime DESC")
    fun getCaloriesFlow(): Flow<List<CaloriesEntity>>

    @Query("SELECT * FROM calories_records WHERE startTime >= :start AND endTime <= :end")
    suspend fun getCalories(start: Instant, end: Instant): List<CaloriesEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCalories(records: List<CaloriesEntity>)

    @Query("DELETE FROM calories_records WHERE id IN (:ids)")
    suspend fun deleteCalories(ids: List<String>)
}

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercise_sessions ORDER BY startTime DESC")
    fun getExerciseFlow(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercise_sessions WHERE startTime >= :start AND endTime <= :end")
    suspend fun getExercise(start: Instant, end: Instant): List<ExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(records: List<ExerciseEntity>)

    @Query("DELETE FROM exercise_sessions WHERE id IN (:ids)")
    suspend fun deleteExercise(ids: List<String>)
}

@Dao
interface SyncMetadataDao {
    @Query("SELECT * FROM sync_metadata WHERE category = :category")
    fun getSyncMetadataFlow(category: String): Flow<SyncMetadataEntity?>

    @Query("SELECT * FROM sync_metadata WHERE category = :category")
    suspend fun getSyncMetadata(category: String): SyncMetadataEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSyncMetadata(metadata: SyncMetadataEntity)

    @Query("DELETE FROM sync_metadata WHERE category = :category")
    suspend fun clearSyncMetadata(category: String)
}
