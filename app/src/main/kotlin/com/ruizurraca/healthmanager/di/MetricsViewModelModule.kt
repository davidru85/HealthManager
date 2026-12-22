package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSyncStatusUseCase
import com.ruizurraca.healthmanager.feature.metrics.calories.CaloriesLabels
import com.ruizurraca.healthmanager.feature.metrics.calories.CaloriesListMapper
import com.ruizurraca.healthmanager.feature.metrics.heartrate.HeartRateCardMapper
import com.ruizurraca.healthmanager.feature.metrics.sleep.SleepDetailMapper
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

/** Bindings the `:feature:metrics` ViewModels need beyond the use cases. */
@Module
@InstallIn(SingletonComponent::class)
object MetricsViewModelModule {
    @Provides
    fun dateFormatters(
        localeProvider: LocaleProvider,
        deviceZone: @JvmSuppressWildcards () -> ZoneId,
    ): DateFormatters = DateFormatters(localeProvider, deviceZone)

    @Provides
    fun today(
        clock: Clock,
        deviceZone: @JvmSuppressWildcards () -> ZoneId,
    ): @JvmSuppressWildcards () -> LocalDate = { clock.instant().atZone(deviceZone()).toLocalDate() }

    @Provides
    fun observeSyncStatus(syncRepository: SyncRepository): ObserveSyncStatusUseCase =
        ObserveSyncStatusUseCase(syncRepository)

    @Provides
    fun caloriesListMapper(
        formatters: Formatters,
        dates: DateFormatters,
        labels: CaloriesLabels,
    ): CaloriesListMapper = CaloriesListMapper(formatters, dates, labels)

    @Provides
    fun heartRateCardMapper(dates: DateFormatters): HeartRateCardMapper = HeartRateCardMapper(dates)

    @Provides
    fun sleepDetailMapper(
        formatters: Formatters,
        dates: DateFormatters,
    ): SleepDetailMapper = SleepDetailMapper(formatters, dates)
}
