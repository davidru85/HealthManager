package com.ruizurraca.healthmanager.di

import android.content.Context
import com.ruizurraca.healthmanager.core.ui.HeartRateChartCardLabels
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

/** The chart's spoken description, translated in `:core:ui`'s resources (P16-21). */
@Module
@InstallIn(SingletonComponent::class)
object HeartRateChartLabelsModule {
    @Provides
    fun heartRateChartCardLabels(
        @ApplicationContext context: Context,
    ): HeartRateChartCardLabels =
        object : HeartRateChartCardLabels {
            override fun description(
                min: Int,
                average: Int,
                max: Int,
            ): String =
                // A plural keeps the sentence translatable for a quantity; the sentence itself is
                // the one P16-21 specifies.
                context.resources.getQuantityString(
                    com.ruizurraca.healthmanager.core.ui.R.plurals.hr_card_description,
                    min,
                    min,
                    average,
                    max,
                )
        }
}
