package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.domain.repository.HeartRateRepository
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateDayUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateRangeUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTodayUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.ZoneId

/**
 * The heart-rate use cases, in their own module: `MetricsUseCasesModule` sits at detekt's function
 * threshold, and one module per screen family keeps the list readable as the phase adds screens.
 */
@Module
@InstallIn(SingletonComponent::class)
object HeartRateUseCasesModule {
    @Provides
    fun observeHeartRateList(
        observeToday: ObserveTodayUseCase,
        syncRepository: com.ruizurraca.healthmanager.core.domain.repository.SyncRepository,
        repository: HeartRateRepository,
        depths: com.ruizurraca.healthmanager.core.domain.repository.HistoryDepthStore,
    ): ObserveHeartRateListUseCase = ObserveHeartRateListUseCase(observeToday, syncRepository, repository, depths)

    @Provides
    fun observeHeartRateDay(
        repository: HeartRateRepository,
        deviceZone: @JvmSuppressWildcards () -> ZoneId,
    ): ObserveHeartRateDayUseCase = ObserveHeartRateDayUseCase(repository, deviceZone)

    @Provides
    fun observeHeartRateRange(repository: HeartRateRepository): ObserveHeartRateRangeUseCase =
        ObserveHeartRateRangeUseCase(repository)
}
