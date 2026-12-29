package com.ruizurraca.healthmanager.di

import androidx.work.WorkManager
import com.ruizurraca.healthmanager.core.data.legacy.LegacyCleanup
import com.ruizurraca.healthmanager.core.data.legacy.LegacyDatabaseCleaner
import com.ruizurraca.healthmanager.core.data.legacy.LegacyWorkCanceller
import com.ruizurraca.healthmanager.core.data.legacy.WorkManagerLegacyWorkCanceller
import com.ruizurraca.healthmanager.core.data.settings.LegacyCleanupFlag
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** The one-time v1 cleanup: delete stale state, await legacy cancellations, then flag it done. */
@Module
@InstallIn(SingletonComponent::class)
object LegacyCleanupModule {
    @Provides
    @Singleton
    fun legacyWorkCanceller(
        workManager: WorkManager,
    ): com.ruizurraca.healthmanager.core.data.legacy.LegacyWorkCanceller =
        com.ruizurraca.healthmanager.core.data.legacy
            .WorkManagerLegacyWorkCanceller(workManager)

    @Provides
    @Singleton
    fun legacyCleanup(
        cleaner: LegacyDatabaseCleaner,
        canceller: com.ruizurraca.healthmanager.core.data.legacy.LegacyWorkCanceller,
        flag: com.ruizurraca.healthmanager.core.data.settings.LegacyCleanupFlag,
    ): com.ruizurraca.healthmanager.core.data.legacy.LegacyCleanup =
        com.ruizurraca.healthmanager.core.data.legacy.LegacyCleanup(
            deleteLegacyData = { cleaner.deleteLegacyDatabase() },
            canceller = canceller,
            flag = flag,
            legacyDatabaseExists = cleaner::exists,
        )
}
