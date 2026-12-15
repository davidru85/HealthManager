package com.ruizurraca.healthmanager.di

import android.content.Context
import androidx.work.WorkManager
import com.ruizurraca.healthmanager.core.data.work.SyncScheduler
import com.ruizurraca.healthmanager.core.data.work.WorkManagerSyncScheduler
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** WorkManager is created by the app's own Configuration.Provider, never by the default initializer. */
@Module
@InstallIn(SingletonComponent::class)
object WorkModule {
    @Provides
    @Singleton
    fun workManager(
        @ApplicationContext context: Context,
    ): WorkManager = WorkManager.getInstance(context)

    @Provides
    @Singleton
    fun syncScheduler(workManager: WorkManager): SyncScheduler = WorkManagerSyncScheduler(workManager)
}
