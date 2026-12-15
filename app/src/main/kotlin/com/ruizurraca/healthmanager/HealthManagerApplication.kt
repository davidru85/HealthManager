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

    override fun onCreate() {
        super.onCreate()
        // The process-level trigger: the first foreground entry starts the sync, never a screen.
        foregroundSync.register()
        // The v1 cleanup runs first and is awaited: scheduling v2 work while a v1 chain can still
        // fire is the duplicate-sync problem the cleanup exists to prevent. If it throws, the flag
        // stays unset and the next launch retries; the controller is not started this time.
        scope.launch {
            legacyCleanup.runOnce()
            backgroundSync.start()
        }
    }

    override val workManagerConfiguration: Configuration
        get() =
            Configuration
                .Builder()
                .setWorkerFactory(workerFactory)
                .build()
}
