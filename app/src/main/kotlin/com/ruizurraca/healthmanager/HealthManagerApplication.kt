package com.ruizurraca.healthmanager

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class HealthManagerApplication :
    Application(),
    Configuration.Provider {
    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var foregroundSync: com.ruizurraca.healthmanager.sync.ForegroundSyncRegistration

    @Inject
    lateinit var backgroundSync: com.ruizurraca.healthmanager.core.data.work.BackgroundSyncController

    @Inject
    lateinit var legacyCleanup: com.ruizurraca.healthmanager.core.data.legacy.LegacyCleanup

    @Inject
    @com.ruizurraca.healthmanager.core.data.di.ApplicationScope
    lateinit var scope: kotlinx.coroutines.CoroutineScope

    @Inject
    lateinit var logger: com.ruizurraca.healthmanager.core.data.sync.SyncLogger

    override fun onCreate() {
        super.onCreate()
        // The process-level trigger: the first foreground entry starts the sync, never a screen.
        foregroundSync.register()
        // The v1 cleanup runs first and is awaited: scheduling v2 work while a v1 chain can still
        // fire is the duplicate-sync problem the cleanup exists to prevent. A failure here is
        // guarded: an exception escaping this launch reaches the thread handler and kills the app,
        // and because the flag stays unset that would be a crash loop on every launch. The controller
        // is not started when the cleanup failed.
        scope.launch {
            val cleanupSucceeded =
                com.ruizurraca.healthmanager.core.data.sync.guardedSuspend(logger, "legacy cleanup") {
                    legacyCleanup.runOnce()
                }
            if (cleanupSucceeded) backgroundSync.start()
        }
    }

    override val workManagerConfiguration: Configuration
        get() =
            Configuration
                .Builder()
                .setWorkerFactory(workerFactory)
                .build()
}
