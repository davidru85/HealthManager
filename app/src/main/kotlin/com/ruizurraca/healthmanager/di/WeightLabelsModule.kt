package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.feature.metrics.R
import com.ruizurraca.healthmanager.feature.metrics.weight.WeightStatLabels
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** The weight list's four captions, bound to resources in `:app`. */
@Module
@InstallIn(SingletonComponent::class)
object WeightLabelsModule {
    @Provides
    fun weightStatLabels(): WeightStatLabels =
        object : WeightStatLabels {
            override fun current(): Int = R.string.weight_current

            override fun min(): Int = R.string.weight_min

            override fun max(): Int = R.string.weight_max

            override fun change(): Int = R.string.weight_change
        }
}
