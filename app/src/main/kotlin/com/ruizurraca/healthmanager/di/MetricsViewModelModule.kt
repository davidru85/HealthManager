package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSyncStatusUseCase
import com.ruizurraca.healthmanager.core.ui.HeartRateChartCardMapper
import com.ruizurraca.healthmanager.feature.calories.calories.CaloriesLabels
import com.ruizurraca.healthmanager.feature.calories.calories.CaloriesListMapper
import com.ruizurraca.healthmanager.feature.sleep.sleep.SleepDetailMapper
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

/** Bindings the list and detail ViewModels need beyond the use cases. */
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
    fun freshnessOfList(
        syncRepository: SyncRepository,
        clock: Clock,
        ticks: kotlinx.coroutines.flow.Flow<Unit>,
    ): com.ruizurraca.healthmanager.core.domain.usecase.FreshnessOfListUseCase =
        com.ruizurraca.healthmanager.core.domain.usecase
            .FreshnessOfListUseCase(syncRepository, clock, ticks)

    @Provides
    fun observeTypeState(
        syncRepository: SyncRepository,
    ): com.ruizurraca.healthmanager.core.domain.usecase.ObserveTypeStateUseCase =
        com.ruizurraca.healthmanager.core.domain.usecase
            .ObserveTypeStateUseCase(syncRepository)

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
    fun heartRateCardMapper(
        dates: DateFormatters,
        labels: com.ruizurraca.healthmanager.core.ui.HeartRateChartCardLabels,
    ): HeartRateChartCardMapper = HeartRateChartCardMapper(dates, labels)

    @Provides
    fun sleepDetailMapper(
        formatters: Formatters,
        dates: DateFormatters,
    ): SleepDetailMapper = SleepDetailMapper(formatters, dates)
}
