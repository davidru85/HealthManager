package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateApplier
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.ZoneId
import javax.inject.Singleton

/**
 * The heart-rate applier. Its own module because `SyncRunnersModule` already sits at the function
 * threshold, and one provider per concern beats raising a limit.
 */
@Module
@InstallIn(SingletonComponent::class)
object HeartRateApplierModule {
    @Provides
    @Singleton
    fun heartRateApplier(
        databaseAccess: DatabaseAccess,
        deviceZone: @kotlin.jvm.JvmSuppressWildcards () -> ZoneId,
    ): HeartRateApplier = HeartRateApplier(databaseAccess) { deviceZone() }
}
