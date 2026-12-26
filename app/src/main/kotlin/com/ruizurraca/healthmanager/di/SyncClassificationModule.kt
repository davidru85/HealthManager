package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.data.sync.SyncExceptionMapper
import com.ruizurraca.healthmanager.core.data.sync.SyncLogger
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * The classification inputs every type syncer needs. Its own module because `WorkModule` sits at the
 * function threshold, and the mapper belongs to the sync graph, not to the work graph.
 */
@Module
@InstallIn(SingletonComponent::class)
object SyncClassificationModule {
    @Provides
    @Singleton
    fun syncExceptionMapper(logger: SyncLogger): com.ruizurraca.healthmanager.core.data.sync.SyncExceptionMapper =
        // One mapper with the real logger: the six per-syncer mappers were created with a no-op
        // lambda, so a classified failure never reached the log at all.
        com.ruizurraca.healthmanager.core.data.sync
            .SyncExceptionMapper(logger::logFailure)

    @Provides
    @Singleton
    fun syncSharedDependencies(
        mapper: com.ruizurraca.healthmanager.core.data.sync.SyncExceptionMapper,
        dataSource: com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource,
        settings: com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository,
        time: SyncTimeConfig,
        historyWindows: com.ruizurraca.healthmanager.core.data.sync.HistoryWindowPolicy,
    ): SyncSharedDependencies =
        SyncSharedDependencies(
            mapper = mapper,
            settings = settings,
            time = time,
            grantedPermissions = { dataSource.grantedPermissions() },
            historyWindows = historyWindows,
        )
}
