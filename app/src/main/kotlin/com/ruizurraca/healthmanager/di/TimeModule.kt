package com.ruizurraca.healthmanager.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import java.time.ZoneId
import javax.inject.Singleton

/** The only place allowed to read the system clock and zone. */
@Module
@InstallIn(SingletonComponent::class)
object TimeModule {
    @Provides
    @Singleton
    fun clock(): Clock = Clock.systemUTC()

    @Provides
    fun deviceZone(): () -> ZoneId = { ZoneId.systemDefault() }

    /**
     * The pair every syncer takes. The zone is built here rather than injected as a parameter:
     * Dagger cannot resolve a bare function type without a qualifier, and adding one for a single
     * caller would be noise. `ZoneId.systemDefault()` is read per call, so travel and DST are seen.
     */
    @Provides
    @Singleton
    fun syncTimeConfig(clock: Clock): SyncTimeConfig =
        SyncTimeConfig(clock = clock, deviceZone = { ZoneId.systemDefault() })
}
