package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.data.sync.TypeSyncer
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateApplier
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateDayResolver
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateSyncer
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.TransactionRunner
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.HealthPermissions
import com.ruizurraca.healthmanager.core.model.HealthDataType
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Singleton

/**
 * Heart rate has two pieces the other types do not: a day resolver with its own priority input, and
 * a syncer whose orphan reconciliation needs the series ids. Its own module keeps
 * [SyncRunnersModule] inside the function threshold.
 */
@Module
@InstallIn(SingletonComponent::class)
object HeartRateSyncModule {
    @Provides
    @Singleton
    fun heartRateDayResolver(
        database: HealthDatabase,
        transactionRunner: TransactionRunner,
        clock: java.time.Clock,
        store: com.ruizurraca.healthmanager.core.data.sync.SourcePriorityStore,
    ): HeartRateDayResolver =
        HeartRateDayResolver(
            heartRateDao = database.heartRateDao(),
            restingHeartRateDao = database.restingHeartRateDao(),
            sourcePriorityDao = database.sourcePriorityDao(),
            transactionRunner = transactionRunner,
            clock = clock,
            sourcePriorityStore = store,
        )

    /** Heart rate: dedup per UTC minute, then the daily summary from the survivors. */
    @Provides
    @Singleton
    @IntoSet
    fun heartRateSyncer(
        dataSource: HealthConnectDataSource,
        stateStore: SyncStateStore,
        resolver: HeartRateDayResolver,
        heartRateApplier: HeartRateApplier,
        databaseAccess: com.ruizurraca.healthmanager.core.database.access.DatabaseAccess,
        shared: SyncSharedDependencies,
    ): TypeSyncer {
        val refresher =
            com.ruizurraca.healthmanager.core.data.sync.heartrate.CondensedDayRefresher(
                dataSource = dataSource,
                databaseAccess = databaseAccess,
                historyGranted = { shared.grantedPermissions().contains(HealthPermissions.HISTORY) },
                zone = shared.time.deviceZone,
                nowEpochMs = { shared.time.clock.millis() },
            )
        return HeartRateSyncer(
            dataSource = dataSource,
            store = stateStore,
            applySamples = { page -> heartRateApplier.apply(page) },
            applyChanges = { page -> heartRateApplier.apply(page) },
            resolveDays = { days -> resolver.resolve(days) },
            idsInWindow = { start, end ->
                databaseAccess.read { it.heartRateDao().seriesIdsInWindow(start, end) }
            },
            mapper = shared.mapper,
            clock = shared.time.clock,
            historyRange = { shared.historyWindows.rangeFor(HealthDataType.HEART_RATE) },
            historyGranted = { shared.grantedPermissions().contains(HealthPermissions.HISTORY) },
            grantedPermissions = { shared.grantedPermissions() },
            refreshCondensed = { records, deleted -> refresher.refresh(records, deleted) },
        )
    }
}
