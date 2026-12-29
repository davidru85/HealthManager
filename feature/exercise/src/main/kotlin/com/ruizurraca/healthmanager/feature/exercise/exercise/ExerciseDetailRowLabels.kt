package com.ruizurraca.healthmanager.feature.exercise.exercise

/**
 * The four summary captions as resource ids. A ViewModel holds this port; `:app` binds it to
 * `R.string`, so no ViewModel depends on a resource table and the mapper stays a pure function.
 */
interface ExerciseDetailRowLabels {
    fun type(): Int

    fun duration(): Int

    fun start(): Int

    fun end(): Int
}
