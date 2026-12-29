package com.ruizurraca.healthmanager.di

import android.content.Context
import com.ruizurraca.healthmanager.feature.heartrate.R
import com.ruizurraca.healthmanager.feature.heartrate.heartrate.HeartRateListLabels
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

/**
 * The heart-rate unit, range and count copy. `heart_range` already exists in `:feature:heartrate`,
 * so this reuses that copy instead of declaring a second one: two resources with one name collide
 * in `:app`, which depends on both features.
 */
@Module
@InstallIn(SingletonComponent::class)
object HeartRateLabelsModule {
    @Provides
    fun heartRateListLabels(
        @ApplicationContext context: Context,
    ): HeartRateListLabels =
        object : HeartRateListLabels {
            override fun unit(): String =
                context.getString(com.ruizurraca.healthmanager.feature.heartrate.R.string.heart_unit)

            override fun range(
                min: String,
                max: String,
            ): String =
                context.getString(
                    com.ruizurraca.healthmanager.feature.heartrate.R.string.heart_range,
                    min,
                    max,
                )

            override fun samples(count: String): String = context.getString(R.string.hr_samples, count)
        }
}
