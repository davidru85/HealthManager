package com.ruizurraca.healthmanager.domain.repository

import com.ruizurraca.healthmanager.domain.model.DailyCalorieTotal
import com.ruizurraca.healthmanager.domain.model.DailyStepTotal
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.model.HourlyStepTotal
import com.ruizurraca.healthmanager.domain.model.SyncChangesResult
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

interface HealthRepository {
    fun getStepsRecordsFlow(): Flow<List<HealthRecord.Steps>>
    fun getWeightRecordsFlow(): Flow<List<HealthRecord.Weight>>
    fun getBodyFatRecordsFlow(): Flow<List<HealthRecord.BodyFat>>
    fun getSleepRecordsFlow(): Flow<List<HealthRecord.Sleep>>
    fun getHeartRateRecordsFlow(): Flow<List<HealthRecord.HeartRate>>
    fun getHeartRateRecordsFlow(start: Instant, end: Instant): Flow<List<HealthRecord.HeartRate>>
    fun getCaloriesRecordsFlow(): Flow<List<HealthRecord.Calories>>
    fun getExerciseRecordsFlow(): Flow<List<HealthRecord.ExerciseActivity>>

    suspend fun getStepsRecords(start: Instant, end: Instant): List<HealthRecord.Steps>
    suspend fun getWeightRecords(start: Instant, end: Instant): List<HealthRecord.Weight>
    suspend fun getBodyFatRecords(start: Instant, end: Instant): List<HealthRecord.BodyFat>
    suspend fun getSleepRecords(start: Instant, end: Instant): List<HealthRecord.Sleep>
    suspend fun getHeartRateRecords(start: Instant, end: Instant): List<HealthRecord.HeartRate>
    suspend fun getCaloriesRecords(start: Instant, end: Instant): List<HealthRecord.Calories>
    suspend fun getExerciseRecords(start: Instant, end: Instant): List<HealthRecord.ExerciseActivity>

    suspend fun insertSteps(records: List<HealthRecord.Steps>)
    suspend fun insertWeight(records: List<HealthRecord.Weight>)
    suspend fun insertBodyFat(records: List<HealthRecord.BodyFat>)
    suspend fun insertSleep(records: List<HealthRecord.Sleep>)
    suspend fun insertHeartRate(records: List<HealthRecord.HeartRate>)
    suspend fun insertCalories(records: List<HealthRecord.Calories>)
    suspend fun insertExercise(records: List<HealthRecord.ExerciseActivity>)

    suspend fun deleteRecords(ids: List<String>)

    suspend fun fetchStepsFromHealthConnect(start: Instant, end: Instant): List<HealthRecord.Steps>
    suspend fun fetchWeightFromHealthConnect(start: Instant, end: Instant): List<HealthRecord.Weight>
    suspend fun fetchBodyFatFromHealthConnect(start: Instant, end: Instant): List<HealthRecord.BodyFat>
    suspend fun fetchSleepFromHealthConnect(start: Instant, end: Instant): List<HealthRecord.Sleep>
    suspend fun fetchHeartRateFromHealthConnect(start: Instant, end: Instant): List<HealthRecord.HeartRate>
    suspend fun syncHeartRateRecords(start: Instant, end: Instant)

    /**
     * De-duplicated totals straight from Health Connect's aggregation API.
     */
    suspend fun fetchDailyHeartRateSummariesFromHealthConnect(
        startDate: LocalDate,
        endDateExclusive: LocalDate
    ): List<com.ruizurraca.healthmanager.domain.analytics.DailyHeartRateSummary>

    suspend fun fetchCaloriesFromHealthConnect(start: Instant, end: Instant): List<HealthRecord.Calories>
    suspend fun fetchExerciseFromHealthConnect(start: Instant, end: Instant): List<HealthRecord.ExerciseActivity>

    /**
     * De-duplicated totals straight from Health Connect's aggregation API. Unlike the
     * `fetch*FromHealthConnect` record readers above, these collapse overlapping records
     * written by different apps, so they match what Health Connect and Google Health display.
     */
    suspend fun fetchDailyStepTotalsFromHealthConnect(
        startDate: LocalDate,
        endDateExclusive: LocalDate
    ): List<DailyStepTotal>

    suspend fun fetchHourlyStepTotalsFromHealthConnect(date: LocalDate): List<HourlyStepTotal>

    suspend fun fetchDailyCalorieTotalsFromHealthConnect(
        startDate: LocalDate,
        endDateExclusive: LocalDate
    ): List<DailyCalorieTotal>

    suspend fun getChangesToken(category: String): String
    suspend fun getChanges(category: String, token: String): SyncChangesResult
}
