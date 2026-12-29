package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.domain.usecase.PeriodicTicksUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * What the dashboard header needs beyond the domain use cases. Each card ViewModel lives in its type
 * module and is injected directly (ADR-034), so the six card use cases no longer need a bundle here.
 */
@Module
@InstallIn(SingletonComponent::class)
object DashboardModule {
    /**
     * The one-minute tick the header's age line listens to. It is a singleton so two recompositions
     * do not start two timers, and the dashboard is its only consumer.
     */
    @Provides
    fun periodicTicks(): PeriodicTicksUseCase = PeriodicTicksUseCase()

    @Provides
    @javax.inject.Singleton
    fun dashboardTicks(ticks: PeriodicTicksUseCase): kotlinx.coroutines.flow.Flow<Unit> = ticks()

    @Provides
    fun dashboardUpstream(
        observeDashboard: com.ruizurraca.healthmanager.core.domain.usecase.ObserveDashboardUseCase,
    ): kotlinx.coroutines.flow.Flow<com.ruizurraca.healthmanager.core.domain.usecase.DashboardState> =
        // The header ViewModel takes the stream, not the use case: it maps and forwards, and never
        // starts a sync from `init`.
        observeDashboard()
}
