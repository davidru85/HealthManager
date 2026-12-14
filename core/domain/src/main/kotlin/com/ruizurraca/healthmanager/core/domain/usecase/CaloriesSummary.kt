package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.model.DailyCalories

data class CaloriesSummary(
    val today: DailyCalories?,
    val recent: List<DailyCalories>,
)
