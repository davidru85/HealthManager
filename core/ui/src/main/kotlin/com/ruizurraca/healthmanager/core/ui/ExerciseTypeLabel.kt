package com.ruizurraca.healthmanager.core.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ruizurraca.healthmanager.core.model.ExerciseType

@Composable
fun exerciseTypeLabel(type: ExerciseType): String = stringResource(exerciseTypeLabelRes(type))

/** Exhaustive on purpose: a new type must be a compile error here, not a blank label. */
@StringRes
fun exerciseTypeLabelRes(type: ExerciseType): Int =
    when (type) {
        ExerciseType.RUNNING -> R.string.exercise_type_running
        ExerciseType.WALKING -> R.string.exercise_type_walking
        ExerciseType.BIKING -> R.string.exercise_type_biking
        ExerciseType.STRENGTH_TRAINING -> R.string.exercise_type_strength
        ExerciseType.SWIMMING -> R.string.exercise_type_swimming
        ExerciseType.YOGA -> R.string.exercise_type_yoga
        ExerciseType.OTHER, ExerciseType.UNKNOWN -> R.string.exercise_type_other
    }
