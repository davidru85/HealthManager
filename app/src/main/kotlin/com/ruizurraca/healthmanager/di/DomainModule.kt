package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.domain.repository.CaloriesRepository
import com.ruizurraca.healthmanager.core.domain.repository.ExerciseRepository
import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.domain.repository.HeartRateRepository
import com.ruizurraca.healthmanager.core.domain.repository.SleepRepository
import com.ruizurraca.healthmanager.core.domain.repository.StepsRepository
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.domain.repository.WeightRepository
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveCaloriesCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveDashboardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveExerciseCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSleepCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTodayUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveWeightCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.dashboard.DashboardCardSources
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
        deviceZone: @JvmSuppressWildcards () -> ZoneId,
    ): ObserveTodayUseCase = ObserveTodayUseCase(clock, deviceZone)

    @Provides
    fun observeStepsCard(
        observeToday: ObserveTodayUseCase,
        syncRepository: SyncRepository,
        repository: StepsRepository,
    ): ObserveStepsCardUseCase = ObserveStepsCardUseCase(observeToday, syncRepository, repository)

    @Provides
    fun observeWeightCard(
        observeToday: ObserveTodayUseCase,
        syncRepository: SyncRepository,
        repository: WeightRepository,
    ): ObserveWeightCardUseCase = ObserveWeightCardUseCase(observeToday, syncRepository, repository)

    @Provides
    fun observeHeartRateCard(
        observeToday: ObserveTodayUseCase,
        syncRepository: SyncRepository,
        repository: HeartRateRepository,
    ): ObserveHeartRateCardUseCase = ObserveHeartRateCardUseCase(observeToday, syncRepository, repository)

    @Provides
    fun observeCaloriesCard(
        observeToday: ObserveTodayUseCase,
        syncRepository: SyncRepository,
        repository: CaloriesRepository,
    ): ObserveCaloriesCardUseCase = ObserveCaloriesCardUseCase(observeToday, syncRepository, repository)

    @Provides
    fun observeSleepCard(
        observeToday: ObserveTodayUseCase,
        syncRepository: SyncRepository,
        repository: SleepRepository,
    ): ObserveSleepCardUseCase = ObserveSleepCardUseCase(observeToday, syncRepository, repository)

    @Provides
    fun observeExerciseCard(
        observeToday: ObserveTodayUseCase,
        syncRepository: SyncRepository,
        repository: ExerciseRepository,
    ): ObserveExerciseCardUseCase = ObserveExerciseCardUseCase(observeToday, syncRepository, repository)

    @Provides
    fun observeDashboard(
        observeToday: ObserveTodayUseCase,
        syncRepository: SyncRepository,
        healthAccess: HealthAccessRepository,
    ): ObserveDashboardUseCase = ObserveDashboardUseCase(observeToday, syncRepository, healthAccess)

    @Provides
    fun requestSync(syncRepository: SyncRepository): RequestSyncUseCase = RequestSyncUseCase(syncRepository)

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
}
