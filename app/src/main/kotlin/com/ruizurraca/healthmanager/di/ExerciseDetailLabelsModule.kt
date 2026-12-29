package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.feature.exercise.R
import com.ruizurraca.healthmanager.feature.exercise.exercise.ExerciseDetailRowLabels
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Binds the detail's four captions to resources in `:app`, never inside a ViewModel. */
@Module
@InstallIn(SingletonComponent::class)
object ExerciseDetailLabelsModule {
    @Provides
    fun exerciseDetailRowLabels(): ExerciseDetailRowLabels =
        object : ExerciseDetailRowLabels {
            override fun type(): Int = R.string.exercise_row_type

            override fun duration(): Int = R.string.exercise_row_duration

            override fun start(): Int = R.string.exercise_row_start

            override fun end(): Int = R.string.exercise_row_end
        }
}
