package com.ruizurraca.healthmanager.di

import android.content.Context
import com.ruizurraca.healthmanager.feature.steps.steps.StepsDayLabels
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

/** The repeated-hour marker, translated in `:feature:steps`' resources (P16-21). */
@Module
@InstallIn(SingletonComponent::class)
object StepsDayLabelsModule {
    @Provides
    fun stepsDayLabels(
        @ApplicationContext context: Context,
    ): StepsDayLabels =
        object : StepsDayLabels {
            override fun repeatedHour(range: String): String =
                context.getString(com.ruizurraca.healthmanager.feature.steps.R.string.steps_hour_second, range)
        }
}
