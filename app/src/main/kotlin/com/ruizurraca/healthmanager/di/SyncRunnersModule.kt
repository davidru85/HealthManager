package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.data.sync.TypeSyncer
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.TransactionRunner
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
    ): com.ruizurraca.healthmanager.core.database.WeightChangeApplier =
        com.ruizurraca.healthmanager.core.database.WeightChangeApplier(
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
    ): com.ruizurraca.healthmanager.core.data.sync.weight.WeightDuplicateResolver =
        com.ruizurraca.healthmanager.core.data.sync.weight.WeightDuplicateResolver(
            weightDao = database.weightDao(),
            sourcePriorityDao = database.sourcePriorityDao(),
            transactionRunner = transactionRunner,
        )

    /** Weight: no aggregate call; the rows are samples and duplicates are flagged, not dropped. */
    @Provides
    @Singleton
    @IntoSet
    fun weightSyncer(
        dataSource: HealthConnectDataSource,
        stateStore: SyncStateStore,
        applier: com.ruizurraca.healthmanager.core.database.WeightChangeApplier,
        resolver: com.ruizurraca.healthmanager.core.data.sync.weight.WeightDuplicateResolver,
        settings: com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository,
        time: SyncTimeConfig,
    ): TypeSyncer =
        com.ruizurraca.healthmanager.core.data.sync.weight.WeightSyncer(
            dataSource = dataSource,
            store = stateStore,
            applyPage = { page, cursor -> applier.apply(page, cursor = cursor) },
            resolveDuplicates = { days -> resolver.resolve(days) },
            mapper =
                com.ruizurraca.healthmanager.core.data.sync
                    .SyncExceptionMapper { },
            clock = time.clock,
            zone = time.deviceZone,
            historyRange = { settings.settings.first().historyRange },
            historyGranted = { dataSource.grantedPermissions().contains(HealthPermissions.HISTORY) },
        )

    @Provides
    @Singleton
    fun exerciseChangeApplier(
        transactionRunner: TransactionRunner,
        database: HealthDatabase,
        clock: java.time.Clock,
    ): com.ruizurraca.healthmanager.core.database.ExerciseChangeApplier =
        com.ruizurraca.healthmanager.core.database.ExerciseChangeApplier(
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
    ): com.ruizurraca.healthmanager.core.data.sync.exercise.ExerciseDuplicateResolver =
        com.ruizurraca.healthmanager.core.data.sync.exercise.ExerciseDuplicateResolver(
            exerciseDao = database.exerciseDao(),
            sourcePriorityDao = database.sourcePriorityDao(),
            transactionRunner = transactionRunner,
        )

    /** Exercise: sessions overlap-checked against their neighbours, flagged not dropped. */
    @Provides
    @Singleton
    @IntoSet
    fun exerciseSyncer(
        dataSource: HealthConnectDataSource,
        stateStore: SyncStateStore,
        applier: com.ruizurraca.healthmanager.core.database.ExerciseChangeApplier,
        resolver: com.ruizurraca.healthmanager.core.data.sync.exercise.ExerciseDuplicateResolver,
        settings: com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository,
        time: SyncTimeConfig,
    ): TypeSyncer =
        com.ruizurraca.healthmanager.core.data.sync.exercise.ExerciseSyncer(
            dataSource = dataSource,
            store = stateStore,
            applyPage = { page, cursor -> applier.apply(page, cursor = cursor) },
            resolveDuplicates = { days -> resolver.resolve(days) },
            mapper =
                com.ruizurraca.healthmanager.core.data.sync
                    .SyncExceptionMapper { },
            clock = time.clock,
            zone = time.deviceZone,
            historyRange = { settings.settings.first().historyRange },
            historyGranted = { dataSource.grantedPermissions().contains(HealthPermissions.HISTORY) },
        )

    @Provides
    @Singleton
    fun sleepChangeApplier(
        transactionRunner: TransactionRunner,
        database: HealthDatabase,
        clock: java.time.Clock,
    ): com.ruizurraca.healthmanager.core.database.SleepChangeApplier =
        com.ruizurraca.healthmanager.core.database.SleepChangeApplier(
            transactionRunner = transactionRunner,
            sleepDao = database.sleepDao(),
            dirtyDayDao = database.dirtyDayDao(),
            syncStateDao = database.syncStateDao(),
            nowEpochMs = { clock.millis() },
        )

    /** Sleep: sessions and stages are replaced as a block; the wake date is the session end. */
    @Provides
    @Singleton
    @IntoSet
    fun sleepSyncer(
        dataSource: HealthConnectDataSource,
        stateStore: SyncStateStore,
        applier: com.ruizurraca.healthmanager.core.database.SleepChangeApplier,
        settings: com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository,
        time: SyncTimeConfig,
    ): TypeSyncer =
        com.ruizurraca.healthmanager.core.data.sync.sleep.SleepSyncer(
            dataSource = dataSource,
            store = stateStore,
            applyPage = { page, cursor -> applier.apply(page, cursor = cursor) },
            mapper =
                com.ruizurraca.healthmanager.core.data.sync
                    .SyncExceptionMapper { },
            clock = time.clock,
            zone = time.deviceZone,
            historyRange = { settings.settings.first().historyRange },
            historyGranted = { dataSource.grantedPermissions().contains(HealthPermissions.HISTORY) },
        )

    @Provides
    @Singleton
    fun heartRateDayResolver(
        database: HealthDatabase,
        transactionRunner: TransactionRunner,
        clock: java.time.Clock,
    ): com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateDayResolver =
        com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateDayResolver(
            heartRateDao = database.heartRateDao(),
            sourcePriorityDao = database.sourcePriorityDao(),
            transactionRunner = transactionRunner,
            clock = clock,
        )

    /** Heart rate: dedup per UTC minute, then the daily summary from the survivors. */
    @Provides
    @Singleton
    @IntoSet
    fun heartRateSyncer(
        dataSource: HealthConnectDataSource,
        stateStore: SyncStateStore,
        resolver: com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateDayResolver,
        settings: com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository,
        clock: java.time.Clock,
    ): TypeSyncer =
        com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateSyncer(
            dataSource = dataSource,
            store = stateStore,
            // P5-09 is not implemented (see BACKLOG.md): there is no heart-rate applier, so this
            // returns an empty result. The syncer therefore stores nothing and reports zero, which
            // is why the item is open rather than checked.
            applySamples = {
                com.ruizurraca.healthmanager.core.database.model.ApplyResult(
                    written = 0,
                    skippedStale = 0,
                    deleted = 0,
                    dirtyDays = emptySet(),
                )
            },
            resolveDays = { days -> resolver.resolve(days) },
            mapper =
                com.ruizurraca.healthmanager.core.data.sync
                    .SyncExceptionMapper { },
            clock = clock,
            historyRange = { settings.settings.first().historyRange },
            historyGranted = { dataSource.grantedPermissions().contains(HealthPermissions.HISTORY) },
        )
}
