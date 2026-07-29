package com.ruizurraca.healthmanager.domain.usecase

import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.repository.HealthRepository
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import javax.inject.Inject

class GetHealthDataUseCase @Inject constructor(
    private val healthRepository: HealthRepository
) {
    fun getSteps(): Flow<List<HealthRecord.Steps>> = healthRepository.getStepsRecordsFlow()
    fun getWeight(): Flow<List<HealthRecord.Weight>> = healthRepository.getWeightRecordsFlow()
    fun getBodyFat(): Flow<List<HealthRecord.BodyFat>> = healthRepository.getBodyFatRecordsFlow()
    fun getSleep(): Flow<List<HealthRecord.Sleep>> = healthRepository.getSleepRecordsFlow()
    fun getHeartRate(): Flow<List<HealthRecord.HeartRate>> = healthRepository.getHeartRateRecordsFlow()
    fun getHeartRate(start: Instant, end: Instant): Flow<List<HealthRecord.HeartRate>> =
        healthRepository.getHeartRateRecordsFlow(start, end)
    fun getCalories(): Flow<List<HealthRecord.Calories>> = healthRepository.getCaloriesRecordsFlow()
    fun getExercise(): Flow<List<HealthRecord.ExerciseActivity>> = healthRepository.getExerciseRecordsFlow()
}
