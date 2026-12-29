package com.ruizurraca.healthmanager.feature.exercise.exercise

import com.ruizurraca.healthmanager.core.model.ExerciseType

/**
 * The non-composable port a ViewModel can hold. `:app` binds it to the resource table, which is the
 * only place a raw code becomes text; nothing in a ViewModel reads a resource id directly.
 */
fun interface ExerciseTypeLabels {
    fun label(type: ExerciseType): String
}
