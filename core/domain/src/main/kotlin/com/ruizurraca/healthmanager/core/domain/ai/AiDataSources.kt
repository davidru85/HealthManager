package com.ruizurraca.healthmanager.core.domain.ai

import com.ruizurraca.healthmanager.core.domain.repository.CaloriesRepository
import com.ruizurraca.healthmanager.core.domain.repository.ExerciseRepository
import com.ruizurraca.healthmanager.core.domain.repository.HeartRateRepository
import com.ruizurraca.healthmanager.core.domain.repository.SleepRepository
import com.ruizurraca.healthmanager.core.domain.repository.StepsRepository
import com.ruizurraca.healthmanager.core.domain.repository.WeightRepository

/** The six repositories an AI payload reads. Only what Room already holds is read. */
data class AiDataSources(
    val steps: StepsRepository,
    val calories: CaloriesRepository,
    val weight: WeightRepository,
    val heartRate: HeartRateRepository,
    val sleep: SleepRepository,
    val exercise: ExerciseRepository,
)
