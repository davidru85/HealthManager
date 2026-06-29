package com.ruizurraca.healthmanager.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ruizurraca.healthmanager.data.health.HealthConnectDataSource
import com.ruizurraca.healthmanager.domain.usecase.SyncHealthDataUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext

import com.ruizurraca.healthmanager.domain.repository.CrashReporter

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val syncHealthDataUseCase: SyncHealthDataUseCase,
    private val healthConnectDataSource: HealthConnectDataSource,
    private val crashReporter: CrashReporter
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            // Background reads require the dedicated permission; if it isn't granted there's nothing
            // the worker can do unattended — let the foreground refresh path handle it.
            if (!healthConnectDataSource.hasBackgroundReadPermission()) {
                return@withContext Result.success()
            }
            // Resolve the real history grant so an initial sync uses the 2-year range only when allowed,
            // otherwise HC caps reads at 30 days anyway.
            val hasHistoryPermission = healthConnectDataSource.hasHistoryPermission()

            val categories = listOf("steps", "weight", "sleep", "heart_rate", "calories", "activity")

            // Execute sync for all categories concurrently
            val jobs = categories.map { category ->
                async {
                    syncHealthDataUseCase.syncCategory(category, hasHistoryPermission = hasHistoryPermission)
                }
            }

            val results = jobs.map { it.await() }

            if (results.all { it.isSuccess }) {
                Result.success()
            } else {
                Result.retry()
            }
        } catch (e: Exception) {
            crashReporter.logNonFatal(e, "SyncWorker background task execution failed")
            Result.failure()
        }
    }
}