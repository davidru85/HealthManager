package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.data.sync.TypeSyncer
import com.ruizurraca.healthmanager.core.data.sync.exercise.ExerciseDuplicateResolver
import com.ruizurraca.healthmanager.core.data.sync.exercise.ExerciseSyncer
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateApplier
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateDayResolver
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateSyncer
import com.ruizurraca.healthmanager.core.data.sync.sleep.SleepDuplicateResolver
import com.ruizurraca.healthmanager.core.data.sync.sleep.SleepSyncer
import com.ruizurraca.healthmanager.core.data.sync.weight.WeightDuplicateResolver
import com.ruizurraca.healthmanager.core.data.sync.weight.WeightSyncer
import com.ruizurraca.healthmanager.core.database.ExerciseChangeApplier
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.SleepChangeApplier
import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.database.WeightChangeApplier
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.HealthPermissions
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import kotlinx.coroutines.flow.first
import javax.inject.Singleton

/**
 * One provider per data type. Split from the engine's own module so each file stays under the
 * function threshold; adding a type means adding a provider here, nothing else.
 */
@Module
@InstallIn(SingletonComponent::class)
object SyncRunnersModule {
    @Provides
    @Singleton
    fun weightChangeApplier(
        transactionRunner: TransactionRunner,
        database: HealthDatabase,
        clock: java.time.Clock,
    ): WeightChangeApplier =
        WeightChangeApplier(
            transactionRunner = transactionRunner,
            weightDao = database.weightDao(),
            dirtyDayDao = database.dirtyDayDao(),
            syncStateDao = database.syncStateDao(),
            nowEpochMs = { clock.millis() },
        )

    @Provides
    @Singleton
    fun weightDuplicateResolver(
        database: HealthDatabase,
        transactionRunner: TransactionRunner,
        store: com.ruizurraca.healthmanager.core.data.sync.SourcePriorityStore,
    ): WeightDuplicateResolver =
        WeightDuplicateResolver(
            weightDao = database.weightDao(),
            sourcePriorityDao = database.sourcePriorityDao(),
            transactionRunner = transactionRunner,
            sourcePriorityStore = store,
        )

    /** Weight: no aggregate call; the rows are samples and duplicates are flagged, not dropped. */
    @Provides
    @Singleton
    @IntoSet
    fun weightSyncer(
        dataSource: HealthConnectDataSource,
        stateStore: SyncStateStore,
        applier: WeightChangeApplier,
        resolver: WeightDuplicateResolver,
        shared: SyncSharedDependencies,
    ): TypeSyncer =
        WeightSyncer(
            dataSource = dataSource,
            store = stateStore,
            applyPage = { page, cursor -> applier.apply(page, cursor = cursor) },
            resolveDuplicates = { days -> resolver.resolve(days) },
            mapper = shared.mapper,
            clock = shared.time.clock,
            zone = shared.time.deviceZone,
            historyRange = {
                shared.settings.settings
                    .first()
                    .historyRange
            },
            historyGranted = { shared.grantedPermissions().contains(HealthPermissions.HISTORY) },
        )

    @Provides
    @Singleton
    fun exerciseChangeApplier(
        transactionRunner: TransactionRunner,
        database: HealthDatabase,
        clock: java.time.Clock,
    ): ExerciseChangeApplier =
        ExerciseChangeApplier(
            transactionRunner = transactionRunner,
            exerciseDao = database.exerciseDao(),
            dirtyDayDao = database.dirtyDayDao(),
            syncStateDao = database.syncStateDao(),
            nowEpochMs = { clock.millis() },
        )

    @Provides
    @Singleton
    fun exerciseDuplicateResolver(
        database: HealthDatabase,
        transactionRunner: TransactionRunner,
        store: com.ruizurraca.healthmanager.core.data.sync.SourcePriorityStore,
    ): ExerciseDuplicateResolver =
        ExerciseDuplicateResolver(
            exerciseDao = database.exerciseDao(),
            sourcePriorityDao = database.sourcePriorityDao(),
            transactionRunner = transactionRunner,
            sourcePriorityStore = store,
        )

    /** Exercise: sessions overlap-checked against their neighbours, flagged not dropped. */
    @Provides
    @Singleton
    @IntoSet
    fun exerciseSyncer(
        dataSource: HealthConnectDataSource,
        stateStore: SyncStateStore,
        applier: ExerciseChangeApplier,
        resolver: ExerciseDuplicateResolver,
        shared: SyncSharedDependencies,
    ): TypeSyncer =
        ExerciseSyncer(
            dataSource = dataSource,
            store = stateStore,
            applyPage = { page, cursor -> applier.apply(page, cursor = cursor) },
            resolveDuplicates = { days -> resolver.resolve(days) },
            mapper = shared.mapper,
            clock = shared.time.clock,
            zone = shared.time.deviceZone,
            historyRange = {
                shared.settings.settings
                    .first()
                    .historyRange
            },
            historyGranted = { shared.grantedPermissions().contains(HealthPermissions.HISTORY) },
        )

    @Provides
    @Singleton
    fun sleepChangeApplier(
        transactionRunner: TransactionRunner,
        database: HealthDatabase,
        clock: java.time.Clock,
    ): SleepChangeApplier =
        SleepChangeApplier(
            transactionRunner = transactionRunner,
            sleepDao = database.sleepDao(),
            dirtyDayDao = database.dirtyDayDao(),
            syncStateDao = database.syncStateDao(),
            nowEpochMs = { clock.millis() },
        )

    /** Sleep: sessions and stages are replaced as a block; the wake date is the session end. */
    @Provides
    @Singleton
    fun sleepDuplicateResolver(
        database: HealthDatabase,
        transactionRunner: TransactionRunner,
        store: com.ruizurraca.healthmanager.core.data.sync.SourcePriorityStore,
    ): SleepDuplicateResolver =
        SleepDuplicateResolver(
            sleepDao = database.sleepDao(),
            sourcePriorityDao = database.sourcePriorityDao(),
            transactionRunner = transactionRunner,
            sourcePriorityStore = store,
        )

    @Provides
    @Singleton
    @IntoSet
    fun sleepSyncer(
        dataSource: HealthConnectDataSource,
        stateStore: SyncStateStore,
        applier: SleepChangeApplier,
        resolver: SleepDuplicateResolver,
        shared: SyncSharedDependencies,
    ): TypeSyncer =
        SleepSyncer(
            dataSource = dataSource,
            store = stateStore,
            applyPage = { page, cursor -> applier.apply(page, cursor = cursor) },
            resolveDuplicates = { days -> resolver.resolve(days) },
            mapper = shared.mapper,
            clock = shared.time.clock,
            zone = shared.time.deviceZone,
            historyRange = {
                shared.settings.settings
                    .first()
                    .historyRange
            },
            historyGranted = { shared.grantedPermissions().contains(HealthPermissions.HISTORY) },
        )
}
