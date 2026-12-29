package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.domain.DayAssigner
import com.ruizurraca.healthmanager.core.domain.SleepAssembler
import com.ruizurraca.healthmanager.core.domain.repository.AppLabelRepository
import com.ruizurraca.healthmanager.core.domain.repository.CaloriesRepository
import com.ruizurraca.healthmanager.core.domain.repository.ExerciseRepository
import com.ruizurraca.healthmanager.core.domain.repository.SleepRepository
import com.ruizurraca.healthmanager.core.domain.repository.StepsRepository
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.domain.repository.WeightRepository
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveCaloriesListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveExerciseDetailUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveExerciseListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSleepDetailUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSleepListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsDayUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTodayUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveWeightDetailUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveWeightListUseCase
import com.ruizurraca.healthmanager.feature.exercise.exercise.ExerciseTypeLabels
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * List and detail use cases of phase 11 (ADR-025). They live apart from `DomainModule` because that
 * one already sits at detekt's function threshold, and one module per screen family keeps the list
 * readable as the phase adds screens.
 */
@Module
@InstallIn(SingletonComponent::class)
object MetricsUseCasesModule {
    @Provides
    fun observeStepsList(
        observeToday: ObserveTodayUseCase,
        syncRepository: SyncRepository,
        repository: StepsRepository,
        depths: com.ruizurraca.healthmanager.core.domain.repository.HistoryDepthStore,
    ): ObserveStepsListUseCase = ObserveStepsListUseCase(observeToday, syncRepository, repository, depths)

    @Provides
    fun observeStepsDay(repository: StepsRepository): ObserveStepsDayUseCase = ObserveStepsDayUseCase(repository)

    @Provides
    fun observeSleepDetail(repository: SleepRepository): ObserveSleepDetailUseCase =
        ObserveSleepDetailUseCase(repository)

    @Provides
    fun observeExerciseList(
        observeToday: ObserveTodayUseCase,
        syncRepository: SyncRepository,
        repository: ExerciseRepository,
        depths: com.ruizurraca.healthmanager.core.domain.repository.HistoryDepthStore,
    ): ObserveExerciseListUseCase = ObserveExerciseListUseCase(observeToday, syncRepository, repository, depths)

    @Provides
    fun observeExerciseDetail(
        repository: ExerciseRepository,
        labels: AppLabelRepository,
        typeLabels: ExerciseTypeLabels,
    ): ObserveExerciseDetailUseCase = ObserveExerciseDetailUseCase(repository, labels, typeLabels::label)

    @Provides
    fun observeWeightList(
        observeToday: ObserveTodayUseCase,
        syncRepository: SyncRepository,
        repository: WeightRepository,
        depths: com.ruizurraca.healthmanager.core.domain.repository.HistoryDepthStore,
    ): ObserveWeightListUseCase = ObserveWeightListUseCase(observeToday, syncRepository, repository, depths)

    @Provides
    fun observeWeightDetail(
        repository: WeightRepository,
        labels: AppLabelRepository,
    ): ObserveWeightDetailUseCase = ObserveWeightDetailUseCase(repository, labels)

    @Provides
    fun observeCaloriesList(
        observeToday: ObserveTodayUseCase,
        syncRepository: SyncRepository,
        repository: CaloriesRepository,
        depths: com.ruizurraca.healthmanager.core.domain.repository.HistoryDepthStore,
    ): ObserveCaloriesListUseCase = ObserveCaloriesListUseCase(observeToday, syncRepository, repository, depths)

    @Provides
    fun observeSleepList(
        observeToday: ObserveTodayUseCase,
        syncRepository: SyncRepository,
        repository: SleepRepository,
        dayAssigner: DayAssigner,
        depths: com.ruizurraca.healthmanager.core.domain.repository.HistoryDepthStore,
    ): ObserveSleepListUseCase =
        // The nap rule has one owner (ADR-013); the list asks it, it does not reimplement it.
        ObserveSleepListUseCase(
            observeToday = observeToday,
            syncRepository = syncRepository,
            sleepRepository = repository,
            isNap = SleepAssembler(dayAssigner)::isNap,
            depths = depths,
        )
}
