package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.domain.usecase.ObserveCaloriesCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveExerciseCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSleepCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveWeightCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.PeriodicTicksUseCase
import com.ruizurraca.healthmanager.dashboard.DashboardCardSources
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * The dashboard's composition inputs. It is its own module because `DomainModule` is at detekt's
 * function threshold, and because these six are the only consumers of the card use cases.
 */
@Module
@InstallIn(SingletonComponent::class)
object DashboardModule {
    @Provides
    fun dashboardCardSources(
        steps: ObserveStepsCardUseCase,
        weight: ObserveWeightCardUseCase,
        heartRate: ObserveHeartRateCardUseCase,
        calories: ObserveCaloriesCardUseCase,
        sleep: ObserveSleepCardUseCase,
        exercise: ObserveExerciseCardUseCase,
    ): DashboardCardSources =
        DashboardCardSources(
            steps = steps,
            weight = weight,
            heartRate = heartRate,
            calories = calories,
            sleep = sleep,
            exercise = exercise,
        )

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
