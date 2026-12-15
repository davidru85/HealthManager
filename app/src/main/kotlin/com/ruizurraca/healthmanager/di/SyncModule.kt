package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.data.sync.DailyAggregator
import com.ruizurraca.healthmanager.core.data.sync.SyncEngine
import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.data.sync.TypeSyncer
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.StepsChangeApplier
import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import dagger.Binds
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

    /** The steps runner, registered for real: it maps each SDK page and applies it in one transaction. */
    @Provides
    @Singleton
    @IntoSet
    fun stepsSyncer(
        dataSource: HealthConnectDataSource,
        stateStore: SyncStateStore,
        applier: StepsChangeApplier,
        clock: java.time.Clock,
    ): TypeSyncer =
        com.ruizurraca.healthmanager.core.data.sync.steps.StepsSyncer(
            dataSource = dataSource,
            store = stateStore,
            applyPage = { page -> applier.apply(page) },
            drainDays = { },
            mapper =
                com.ruizurraca.healthmanager.core.data.sync
                    .SyncExceptionMapper { },
            clock = clock,
            zone = { clock.zone },
        )

    @Provides
    @Singleton
    fun syncEngine(syncers: Set<@JvmSuppressWildcards TypeSyncer>): SyncEngine =
        SyncEngine(
            syncers = syncers.toList(),
            permissions = { emptySet() },
            availability = { true },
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
