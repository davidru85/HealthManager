package com.ruizurraca.healthmanager.core.data.work

import android.content.Context
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper

/**
 * One deterministic WorkManager for every test that asserts real work state: a synchronous executor
 * and no sleeps. `WorkInfo` is awaited through the API, never by polling the clock.
 */
class TestWorkManager(
    val workManager: WorkManager,
) {
    suspend fun infos(name: String): List<WorkInfo> = workManager.getWorkInfosForUniqueWork(name).get()

    suspend fun state(name: String): WorkInfo.State? = infos(name).firstOrNull()?.state

    companion object {
        fun create(context: Context): TestWorkManager {
            WorkManagerTestInitHelper.initializeTestWorkManager(
                context,
                Configuration
                    .Builder()
                    .setExecutor(SynchronousExecutor())
                    .setMinimumLoggingLevel(android.util.Log.ERROR)
                    .build(),
            )
            return TestWorkManager(WorkManager.getInstance(context))
        }
    }
}
