package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.data.repository.DuplicateResolvers
import com.ruizurraca.healthmanager.core.data.repository.SourcePriorityRecomputer
import com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator
import com.ruizurraca.healthmanager.core.data.sync.exercise.ExerciseDuplicateResolver
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateDayResolver
import com.ruizurraca.healthmanager.core.data.sync.sleep.SleepDuplicateResolver
import com.ruizurraca.healthmanager.core.data.sync.weight.WeightDuplicateResolver
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.domain.DayAssigner
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

/**
 * The source-priority recomputer. Its own module because the provider needs eight inputs and
 * `DataModule` already sits at the function threshold; one provider per concern beats raising a
 * limit, the same reason `HeartRateApplierModule` exists. [DayAssigner] carries the device zone.
 */
@Module
@InstallIn(SingletonComponent::class)
object SourcePriorityRecomputerModule {
    @Provides
    @Singleton
    fun duplicateResolvers(
        weight: WeightDuplicateResolver,
        exercise: ExerciseDuplicateResolver,
        sleep: SleepDuplicateResolver,
        heartRate: HeartRateDayResolver,
    ): DuplicateResolvers = DuplicateResolvers(weight, exercise, sleep, heartRate)

    @Provides
    @Singleton
    fun sourcePriorityRecomputer(
        coordinator: SyncCoordinator,
        databaseAccess: DatabaseAccess,
        resolvers: DuplicateResolvers,
        clock: Clock,
        days: DayAssigner,
    ): SourcePriorityRecomputer =
        SourcePriorityRecomputer(coordinator, databaseAccess, resolvers, clock) { days.currentZone() }
}
