package com.ruizurraca.healthmanager

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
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

    override fun onCreate() {
        super.onCreate()
        // The process-level trigger: the first foreground entry starts the sync, never a screen.
        foregroundSync.register()
        // Background schedule follows the permission: granted runs it, revoked cancels it.
        backgroundSync.start()
    }

    override val workManagerConfiguration: Configuration
        get() =
            Configuration
                .Builder()
                .setWorkerFactory(workerFactory)
                .build()
}
