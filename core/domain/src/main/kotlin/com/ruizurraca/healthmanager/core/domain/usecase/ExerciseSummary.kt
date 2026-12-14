package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.model.ExerciseSession

/** [recent] is the last week, newest first. */
data class ExerciseSummary(
    val today: List<ExerciseSession>,
    val recent: List<ExerciseSession>,
)
