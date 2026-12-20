package com.ruizurraca.healthmanager.di

import android.content.Context
import com.ruizurraca.healthmanager.feature.metrics.R
import com.ruizurraca.healthmanager.feature.metrics.weight.WeightDetailLabels
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

/** The weight detail's captions and its "no previous" sentence, bound in `:app`. */
@Module
@InstallIn(SingletonComponent::class)
object WeightDetailLabelsModule {
    @Provides
    fun weightDetailLabels(
        @ApplicationContext context: Context,
    ): WeightDetailLabels =
        object : WeightDetailLabels {
            override fun date(): Int = R.string.weight_row_date

            override fun change(): Int = R.string.weight_row_change

            override fun source(): Int = R.string.weight_row_source

            override fun weight(): Int = R.string.weight_value

            override fun noPreviousText(): String = context.getString(R.string.weight_no_previous)
        }
}
