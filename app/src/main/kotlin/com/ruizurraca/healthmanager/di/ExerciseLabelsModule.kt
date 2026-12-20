package com.ruizurraca.healthmanager.di

import android.content.Context
import com.ruizurraca.healthmanager.core.model.ExerciseType
import com.ruizurraca.healthmanager.feature.metrics.exercise.ExerciseTypeLabels
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import com.ruizurraca.healthmanager.feature.exercise.R as ExerciseR

/**
 * The one place a raw exercise code becomes text. `ExerciseType.labelKey` names the resource; this
 * module is the only code that turns that key into a string, so the list, the detail and the card
 * cannot drift into three different label tables.
 */
@Module
@InstallIn(SingletonComponent::class)
object ExerciseLabelsModule {
    @Provides
    fun exerciseTypeLabels(
        @ApplicationContext context: Context,
    ): ExerciseTypeLabels =
        object : ExerciseTypeLabels {
            override fun label(type: ExerciseType): String =
                context.getString(
                    when (type) {
                        ExerciseType.RUNNING -> ExerciseR.string.exercise_type_running
                        ExerciseType.WALKING -> ExerciseR.string.exercise_type_walking
                        ExerciseType.BIKING -> ExerciseR.string.exercise_type_biking
                        ExerciseType.STRENGTH_TRAINING -> ExerciseR.string.exercise_type_strength
                        ExerciseType.SWIMMING -> ExerciseR.string.exercise_type_swimming
                        ExerciseType.YOGA -> ExerciseR.string.exercise_type_yoga
                        ExerciseType.OTHER, ExerciseType.UNKNOWN -> ExerciseR.string.exercise_type_other
                    },
                )
        }
}
