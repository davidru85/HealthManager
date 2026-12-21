package com.ruizurraca.healthmanager.core.database.dao

import androidx.room3.Dao
import androidx.room3.Query

/**
 * Deletes one data type's rows. The tables are named explicitly rather than reached through a
 * generic loop: each type owns a different set, and a silent omission would leave rows the user
 * asked to forget. Cascades remove the children (`sleep_stage`, `heart_rate_sample`).
 */
@Dao
interface TypeWipeDao {
    @Query("DELETE FROM steps_record")
    suspend fun clearStepsRecords()

    @Query("DELETE FROM daily_steps")
    suspend fun clearDailySteps()

    @Query("DELETE FROM calories_record")
    suspend fun clearCaloriesRecords()

    @Query("DELETE FROM daily_calories")
    suspend fun clearDailyCalories()

    @Query("DELETE FROM hourly_steps")
    suspend fun clearHourlySteps()

    @Query("DELETE FROM hourly_calories")
    suspend fun clearHourlyCalories()

    @Query("DELETE FROM exercise_session")
    suspend fun clearExercise()

    @Query("DELETE FROM sleep_session")
    suspend fun clearSleep()

    @Query("DELETE FROM weight_record")
    suspend fun clearWeight()

    @Query("DELETE FROM heart_rate_series")
    suspend fun clearHeartRateSeries()

    @Query("DELETE FROM heart_rate_bucket")
    suspend fun clearHeartRateBuckets()

    @Query("DELETE FROM daily_heart_rate")
    suspend fun clearDailyHeartRate()

    @Query("DELETE FROM resting_heart_rate_record")
    suspend fun clearRestingHeartRate()
}
