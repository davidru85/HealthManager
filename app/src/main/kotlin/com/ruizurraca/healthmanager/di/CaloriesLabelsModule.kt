package com.ruizurraca.healthmanager.di

import android.content.Context
import com.ruizurraca.healthmanager.feature.calories.R
import com.ruizurraca.healthmanager.feature.calories.calories.CaloriesLabels
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

/** The calories row captions and their text, bound in `:app` so the mapper stays pure. */
@Module
@InstallIn(SingletonComponent::class)
object CaloriesLabelsModule {
    @Provides
    fun caloriesLabels(
        @ApplicationContext context: Context,
    ): CaloriesLabels =
        object : CaloriesLabels {
            override fun totalHour(): Int = R.string.calories_total_hour

            override fun activeHour(): Int = R.string.calories_active_hour

            override fun text(key: Int): String = context.getString(key)
        }
}
