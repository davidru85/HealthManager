package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.data.sync.ForegroundSyncObserver
import com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator
import com.ruizurraca.healthmanager.core.data.sync.SyncEngine
import com.ruizurraca.healthmanager.core.data.sync.SyncRunner
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import java.time.Duration
import javax.inject.Singleton

/** The one entry point every trigger goes through, and the runner it wraps. */
@Module
@InstallIn(SingletonComponent::class)
object SyncCoordinatorModule {
    @Provides
    @Singleton
    fun syncRunner(engine: SyncEngine): SyncRunner =
        SyncRunner { trigger, status ->
            // The engine's own report is the coordinator's answer; the pending set comes from its order.
            status(engine.registeredTypes)
            engine.syncAll(trigger.name)
        }

    @Provides
    @Singleton
    fun syncCoordinator(
        runner: SyncRunner,
        clock: Clock,
        database: HealthDatabase,
    ): SyncCoordinator =
        SyncCoordinator(
            runner = runner,
            clock = clock,
            throttleWindow = Duration.ofMinutes(THROTTLE_MINUTES),
            lastRunAtEpochMs = { database.syncStateDao().latestSuccessAtEpochMs() },
        )

    @Provides
    @Singleton
    fun foregroundSyncObserver(coordinator: SyncCoordinator): ForegroundSyncObserver =
        ForegroundSyncObserver(coordinator)

    private const val THROTTLE_MINUTES = 5L
}
