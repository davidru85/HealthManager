package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.data.sync.DailyAggregator
import com.ruizurraca.healthmanager.core.data.sync.HourlyDayWriter
import com.ruizurraca.healthmanager.core.data.sync.SyncEngine
import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.data.sync.TypeSyncer
import com.ruizurraca.healthmanager.core.data.sync.calories.CaloriesDayWriter
import com.ruizurraca.healthmanager.core.data.sync.calories.CaloriesSyncer
import com.ruizurraca.healthmanager.core.data.sync.steps.StepsDayWriter
import com.ruizurraca.healthmanager.core.data.sync.steps.StepsSyncer
import com.ruizurraca.healthmanager.core.database.CaloriesChangeApplier
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.StepsChangeApplier
import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.healthconnect.HcAvailability
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.HealthPermissions
import com.ruizurraca.healthmanager.core.model.HealthDataType
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import dagger.multibindings.Multibinds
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
    fun syncStateStore(databaseAccess: DatabaseAccess): SyncStateStore = SyncStateStore(databaseAccess)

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
    fun hourlyDayWriter(
        dataSource: HealthConnectDataSource,
        transactionRunner: TransactionRunner,
        database: HealthDatabase,
        clock: java.time.Clock,
        deviceZone: @kotlin.jvm.JvmSuppressWildcards () -> java.time.ZoneId,
    ): HourlyDayWriter =
        HourlyDayWriter(
            dataSource = dataSource,
            transactionRunner = transactionRunner,
            database = database,
            clock = clock,
            zone = deviceZone,
        )

    @Provides
    @Singleton
    fun stepsDayWriter(
        aggregator: DailyAggregator,
        transactionRunner: TransactionRunner,
        database: HealthDatabase,
        clock: java.time.Clock,
        hourlyWriter: HourlyDayWriter,
    ): StepsDayWriter =
        StepsDayWriter(
            aggregator = aggregator,
            transactionRunner = transactionRunner,
            database = database,
            clock = clock,
            hourlyWriter = hourlyWriter,
        )

    /** The steps runner, registered for real: it maps each SDK page and applies it in one transaction. */
    @Provides
    @Singleton
    @IntoSet
    fun stepsSyncer(
        dataSource: HealthConnectDataSource,
        stateStore: SyncStateStore,
        applier: StepsChangeApplier,
        dayWriter: StepsDayWriter,
        shared: SyncSharedDependencies,
    ): TypeSyncer =
        StepsSyncer(
            dataSource = dataSource,
            store = stateStore,
            applyPage = { page, cursor -> applier.apply(page, cursor = cursor) },
            drainDays = { pending ->
                dayWriter.drain(pending)
                pending.size
            },
            mapper = shared.mapper,
            clock = shared.time.clock,
            zone = shared.time.deviceZone,
            historyRange = { shared.historyWindows.rangeFor(HealthDataType.STEPS) },
            historyGranted = { shared.grantedPermissions().contains(HealthPermissions.HISTORY) },
        )

    @Provides
    @Singleton
    fun caloriesDayWriter(
        aggregator: DailyAggregator,
        transactionRunner: TransactionRunner,
        database: HealthDatabase,
        dataSource: HealthConnectDataSource,
        clock: java.time.Clock,
        hourlyWriter: HourlyDayWriter,
    ): CaloriesDayWriter =
        CaloriesDayWriter(
            aggregator = aggregator,
            transactionRunner = transactionRunner,
            database = database,
            clock = clock,
            grantedPermissions = { dataSource.grantedPermissions() },
            hourlyWriter = hourlyWriter,
        )

    @Provides
    @Singleton
    fun caloriesChangeApplier(
        transactionRunner: TransactionRunner,
        database: HealthDatabase,
        clock: java.time.Clock,
    ): CaloriesChangeApplier =
        CaloriesChangeApplier(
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
        applier: CaloriesChangeApplier,
        dayWriter: CaloriesDayWriter,
        database: HealthDatabase,
        shared: SyncSharedDependencies,
    ): TypeSyncer =
        CaloriesSyncer(
            dataSource = dataSource,
            store = stateStore,
            applyPage = { page, cursor -> applier.apply(page, cursor = cursor) },
            drainDays = { pending ->
                dayWriter.drain(pending)
                pending.size
            },
            mapper = shared.mapper,
            clock = shared.time.clock,
            zone = shared.time.deviceZone,
            historyRange = { shared.historyWindows.rangeFor(HealthDataType.CALORIES) },
            historyGranted = { shared.grantedPermissions().contains(HealthPermissions.HISTORY) },
            grantedPermissions = { dataSource.grantedPermissions() },
            storedActiveIds = { database.caloriesDao().idsOfKind(CaloriesSyncer.ACTIVE_KIND) },
        )

    @Provides
    @Singleton
    fun syncEngine(
        syncers: Set<@JvmSuppressWildcards TypeSyncer>,
        dataSource: HealthConnectDataSource,
        clock: java.time.Clock,
        stateStore: SyncStateStore,
        logger: com.ruizurraca.healthmanager.core.data.sync.SyncLogger,
    ): SyncEngine =
        SyncEngine(
            syncers = syncers.toList(),
            clock = clock,
            onPermissionSkipped = { type -> stateStore.markPermissionMissing(type, true) },
            onPermissionPresent = { type -> stateStore.markPermissionMissing(type, false) },
            // The real grants: a runner is skipped exactly when Health Connect has not granted its
            // permission. Hardcoding an empty set made every type look unauthorized on device.
            permissions = { dataSource.grantedPermissions() },
            availability = { dataSource.availability() == HcAvailability.AVAILABLE },
            logger = { line -> logger.logFailure("read-only pass: $line") },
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
