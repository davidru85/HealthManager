package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.data.sync.DailyAggregator
import com.ruizurraca.healthmanager.core.data.sync.SyncEngine
import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.data.sync.TypeSyncer
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.StepsChangeApplier
import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.healthconnect.HcAvailability
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.HealthPermissions
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import dagger.multibindings.Multibinds
import kotlinx.coroutines.flow.first
import javax.inject.Singleton

/**
 * Engine wiring. The runner list is empty until a type is registered; the steps syncer is built
 * here because it needs the applier, the state store and the aggregator together.
 */
@Module
@InstallIn(SingletonComponent::class)
object SyncModule {
    @Provides
    @Singleton
    fun syncStateStore(
        databaseAccess: com.ruizurraca.healthmanager.core.database.access.DatabaseAccess,
    ): SyncStateStore = SyncStateStore(databaseAccess)

    @Provides
    @Singleton
    fun dailyAggregator(dataSource: HealthConnectDataSource): DailyAggregator = DailyAggregator(dataSource)

    @Provides
    @Singleton
    fun stepsChangeApplier(
        transactionRunner: TransactionRunner,
        database: HealthDatabase,
        clock: java.time.Clock,
    ): StepsChangeApplier =
        StepsChangeApplier(
            transactionRunner = transactionRunner,
            stepsDao = database.stepsDao(),
            dirtyDayDao = database.dirtyDayDao(),
            syncStateDao = database.syncStateDao(),
            nowEpochMs = { clock.millis() },
        )

    @Provides
    @Singleton
    fun stepsDayWriter(
        aggregator: DailyAggregator,
        transactionRunner: TransactionRunner,
        database: HealthDatabase,
        clock: java.time.Clock,
    ): com.ruizurraca.healthmanager.core.data.sync.steps.StepsDayWriter =
        com.ruizurraca.healthmanager.core.data.sync.steps.StepsDayWriter(
            aggregator = aggregator,
            transactionRunner = transactionRunner,
            database = database,
            clock = clock,
        )

    /** The steps runner, registered for real: it maps each SDK page and applies it in one transaction. */
    @Provides
    @Singleton
    @IntoSet
    fun stepsSyncer(
        dataSource: HealthConnectDataSource,
        stateStore: SyncStateStore,
        applier: StepsChangeApplier,
        dayWriter: com.ruizurraca.healthmanager.core.data.sync.steps.StepsDayWriter,
        settings: com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository,
        time: SyncTimeConfig,
    ): TypeSyncer =
        com.ruizurraca.healthmanager.core.data.sync.steps.StepsSyncer(
            dataSource = dataSource,
            store = stateStore,
            applyPage = { page, cursor -> applier.apply(page, cursor = cursor) },
            drainDays = { pending ->
                dayWriter.drain(pending)
                pending.size
            },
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
    fun caloriesDayWriter(
        aggregator: DailyAggregator,
        transactionRunner: TransactionRunner,
        database: HealthDatabase,
        dataSource: HealthConnectDataSource,
        clock: java.time.Clock,
    ): com.ruizurraca.healthmanager.core.data.sync.calories.CaloriesDayWriter =
        com.ruizurraca.healthmanager.core.data.sync.calories.CaloriesDayWriter(
            aggregator = aggregator,
            transactionRunner = transactionRunner,
            database = database,
            clock = clock,
            grantedPermissions = { dataSource.grantedPermissions() },
        )

    @Provides
    @Singleton
    fun caloriesChangeApplier(
        transactionRunner: TransactionRunner,
        database: HealthDatabase,
        clock: java.time.Clock,
    ): com.ruizurraca.healthmanager.core.database.CaloriesChangeApplier =
        com.ruizurraca.healthmanager.core.database.CaloriesChangeApplier(
            transactionRunner = transactionRunner,
            caloriesDao = database.caloriesDao(),
            dirtyDayDao = database.dirtyDayDao(),
            syncStateDao = database.syncStateDao(),
            nowEpochMs = { clock.millis() },
        )

    /** Calories: total is required, active is optional and its permission is checked per run. */
    @Provides
    @Singleton
    @IntoSet
    fun caloriesSyncer(
        dataSource: HealthConnectDataSource,
        stateStore: SyncStateStore,
        applier: com.ruizurraca.healthmanager.core.database.CaloriesChangeApplier,
        dayWriter: com.ruizurraca.healthmanager.core.data.sync.calories.CaloriesDayWriter,
        settings: com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository,
        time: SyncTimeConfig,
    ): TypeSyncer =
        com.ruizurraca.healthmanager.core.data.sync.calories.CaloriesSyncer(
            dataSource = dataSource,
            store = stateStore,
            applyPage = { page, cursor -> applier.apply(page, cursor = cursor) },
            drainDays = { pending ->
                dayWriter.drain(pending)
                pending.size
            },
            mapper =
                com.ruizurraca.healthmanager.core.data.sync
                    .SyncExceptionMapper { },
            clock = time.clock,
            zone = time.deviceZone,
            historyRange = { settings.settings.first().historyRange },
            historyGranted = { dataSource.grantedPermissions().contains(HealthPermissions.HISTORY) },
            grantedPermissions = { dataSource.grantedPermissions() },
        )

    @Provides
    @Singleton
    fun syncEngine(
        syncers: Set<@JvmSuppressWildcards TypeSyncer>,
        dataSource: HealthConnectDataSource,
        clock: java.time.Clock,
    ): SyncEngine =
        SyncEngine(
            syncers = syncers.toList(),
            clock = clock,
            // The real grants: a runner is skipped exactly when Health Connect has not granted its
            // permission. Hardcoding an empty set made every type look unauthorized on device.
            permissions = { dataSource.grantedPermissions() },
            availability = { dataSource.availability() == HcAvailability.AVAILABLE },
        )
}

/**
 * The engine takes every registered runner as a set. Types are added here one at a time by
 * P5-05..P5-10; an empty set keeps the engine valid while a type is still being built.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class TypeSyncerModule {
    @Multibinds
    abstract fun typeSyncers(): Set<TypeSyncer>
}
