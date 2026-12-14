package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTodayUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import java.time.ZoneId

/** Use cases are plain classes; Hilt only assembles the ones whose ports are bound. */
@Module
@InstallIn(SingletonComponent::class)
object DomainModule {
    @Provides
    fun observeToday(
        clock: Clock,
        deviceZone: () -> ZoneId,
    ): ObserveTodayUseCase = ObserveTodayUseCase(clock, deviceZone)
}
