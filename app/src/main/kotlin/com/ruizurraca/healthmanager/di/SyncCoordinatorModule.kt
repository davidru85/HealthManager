package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.data.sync.ForegroundSyncObserver
import com.ruizurraca.healthmanager.core.data.sync.HourlyBackfill
import com.ruizurraca.healthmanager.core.data.sync.HourlyDayWriter
import com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator
import com.ruizurraca.healthmanager.core.data.sync.SyncEngine
import com.ruizurraca.healthmanager.core.data.sync.SyncLogger
import com.ruizurraca.healthmanager.core.data.sync.SyncPasses
import com.ruizurraca.healthmanager.core.data.sync.SyncRunner
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.HealthPermissions
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.model.HealthDataType
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.Duration
import javax.inject.Singleton

/** The one entry point every trigger goes through, and the runner it wraps. */
@Module
@InstallIn(SingletonComponent::class)
object SyncCoordinatorModule {
    @Provides
    @Singleton
    fun hourlyBackfill(
        writer: HourlyDayWriter,
        settings: SettingsRepository,
        clock: Clock,
        dataSource: HealthConnectDataSource,
        logger: SyncLogger,
        deviceZone: @kotlin.jvm.JvmSuppressWildcards () -> java.time.ZoneId,
    ): HourlyBackfill =
        HourlyBackfill(
            writer = writer,
            settings = settings,
            clock = clock,
            deviceZone = deviceZone,
            grantedClasses = {
                // SC-48: the active class is requested only while its own permission is granted.
                val granted = dataSource.grantedPermissions()
                buildSet {
                    add(HcRecordClass.CALORIES_TOTAL)
                    if (HealthPermissions.optional(HealthDataType.CALORIES).all { it in granted }) {
                        add(HcRecordClass.CALORIES_ACTIVE)
                    }
                }
            },
            logger = logger,
        )

    /**
     * The one runner every trigger goes through. The hourly backfill runs **after** the engine and
     * inside the same exclusive lock, so it never interleaves with a sync; its failure is logged
     * and swallowed because it is not a sync and must not mark a type failed.
     */
    @Provides
    @Singleton
    fun syncRunner(
        engine: SyncEngine,
        passes: SyncPasses,
        backfill: HourlyBackfill,
        settle: com.ruizurraca.healthmanager.core.data.repository.HistorySettle,
    ): SyncRunner =
        SyncRunner { trigger, status ->
            // The engine's own report is the coordinator's answer; the pending set comes from its order.
            status(engine.registeredTypes)
            // ADR-031: today for every permitted type **before** any import block, then the per-type
            // sync. The pass never moves a token or a cursor, so the import that follows still sees
            // every change it would have seen.
            passes.today()
            val report = engine.syncAll(trigger.name)
            // ADR-032: a depth is loaded only once its import finished; anything else leaves `loaded`.
            HealthDataType.entries.forEach { type -> settle.settle(type) }
            // ADR-031: after the per-type sync, the previous 30 days once per local day and type.
            passes.recent()
            backfill.runIfNeeded()
            report
        }

    @Provides
    @Singleton
    fun syncPasses(
        engine: SyncEngine,
        clock: Clock,
        deviceZone: @kotlin.jvm.JvmSuppressWildcards () -> java.time.ZoneId,
        recentReads: com.ruizurraca.healthmanager.core.domain.repository.RecentReadStore,
        stateStore: com.ruizurraca.healthmanager.core.data.sync.SyncStateStore,
        dataSource: com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource,
    ): SyncPasses =
        SyncPasses(
            engine = engine,
            clock = clock,
            zone = deviceZone,
            recentReads = recentReads,
            syncState = stateStore,
            historyGranted = {
                HealthPermissions.HISTORY in dataSource.grantedPermissions()
            },
        )

    @Provides
    @Singleton
    fun syncCoordinator(
        runner: SyncRunner,
        clock: Clock,
        database: HealthDatabase,
        settings: SettingsRepository,
        healthAccess: HealthAccessRepository,
    ): SyncCoordinator =
        SyncCoordinator(
            runner = runner,
            clock = clock,
            throttleWindow = Duration.ofMinutes(THROTTLE_MINUTES),
            lastRunAtEpochMs = { database.syncStateDao().latestSuccessAtEpochMs() },
            mayRun = { !healthAccess.isUnlinked && settings.settings.first().onboardingCompleted },
        )

    @Provides
    @Singleton
    fun foregroundSyncObserver(coordinator: SyncCoordinator): ForegroundSyncObserver =
        ForegroundSyncObserver(coordinator)

    private const val THROTTLE_MINUTES = 5L
}
