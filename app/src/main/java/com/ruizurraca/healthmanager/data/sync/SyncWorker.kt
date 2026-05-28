package com.ruizurraca.healthmanager.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ruizurraca.healthmanager.domain.usecase.SyncHealthDataUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val syncHealthDataUseCase: SyncHealthDataUseCase
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val categories = listOf("steps", "weight", "sleep", "heart_rate", "calories", "activity")
        
        // Execute sync for all categories concurrently
        val jobs = categories.map { category ->
            async {
                syncHealthDataUseCase.syncCategory(category, hasHistoryPermission = true)
            }
        }

        val results = jobs.map { it.await() }
        
        if (results.all { it.isSuccess }) {
            Result.success()
        } else {
            Result.retry()
        }
    }
}
