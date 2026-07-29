package com.ruizurraca.healthmanager.domain.usecase

import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.model.SyncMetadata
import com.ruizurraca.healthmanager.domain.model.SyncMetadata.SyncStatus
import com.ruizurraca.healthmanager.domain.repository.CrashReporter
import com.ruizurraca.healthmanager.domain.repository.HealthRepository
import com.ruizurraca.healthmanager.domain.repository.SyncMetadataRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject

class SyncHealthDataUseCase @Inject constructor(
    private val healthRepository: HealthRepository,
    private val syncMetadataRepository: SyncMetadataRepository,
    private val crashReporter: CrashReporter,
    private val logStepsDiagnostics: LogStepsDiagnosticsUseCase
) {
    suspend fun syncCategory(category: String, hasHistoryPermission: Boolean): Result<Unit> {
        return runCatching {
            val metadata = syncMetadataRepository.getSyncMetadata(category)
            val isFullSyncCompleted =
                metadata?.lastFullSyncStatus == SyncStatus.COMPLETED && metadata.changesToken != null

            if (!isFullSyncCompleted) {
                runInitialSync(category, hasHistoryPermission)
            } else {
                runIncrementalSync(category, metadata!!)
            }

            // Sync Heart Rate telemetry for sessions if needed
            if (category.equals("sleep", ignoreCase = true) || category.equals("activity", ignoreCase = true)) {
                syncCategory("heart_rate", hasHistoryPermission)
            }

            if (category.equals(STEPS_CATEGORY, ignoreCase = true)) {
                // Debug-only comparison of Health Connect's de-duplicated totals against the
                // raw sums. Never allowed to fail the sync it is observing.
                runCatching { logStepsDiagnostics() }
                    .onFailure { crashReporter.logNonFatal(it, "Steps diagnostics failed") }
            }
        }
    }

    private suspend fun runInitialSync(category: String, hasHistoryPermission: Boolean) {
        val now = Instant.now()
        val start = if (hasHistoryPermission) {
            now.minus(730, ChronoUnit.DAYS) // 2 years history
        } else {
            now.minus(30, ChronoUnit.DAYS) // 30 days default limit
        }

        // 1. Mark sync as in-progress
        val initialMetadata = SyncMetadata(
            category = category,
            lastFullSyncStatus = SyncStatus.IN_PROGRESS,
            fullSyncStartBoundary = start,
            fullSyncEndBoundary = now,
            lastImportedTimeWindow = start,
            changesToken = null,
            lastIncrementalSyncTime = null,
            lastSyncFailureTime = null,
            lastSyncFailureReason = null
        )
        syncMetadataRepository.saveSyncMetadata(initialMetadata)

        try {
            // 2. Fetch baseline changes token BEFORE querying data (baseline marker)
            val baselineToken = healthRepository.getChangesToken(category)

            // 3. Fetch and insert raw records with chunked strategy for high-volume data
            if (category.equals("heart_rate", ignoreCase = true)) {
                syncHeartRateInChunks(start, now)
            } else {
                fetchAndPersistRecords(category, start, now)
            }

            // 4. Mark full sync completed
            val completedMetadata = initialMetadata.copy(
                lastFullSyncStatus = SyncStatus.COMPLETED,
                changesToken = baselineToken,
                lastIncrementalSyncTime = now
            )
            syncMetadataRepository.saveSyncMetadata(completedMetadata)

            // 5. Catch up on any changes that happened during sync
            runIncrementalSync(category, completedMetadata)
        } catch (e: Exception) {
            crashReporter.logNonFatal(e, "Initial sync failed for category $category")
            val failedMetadata = initialMetadata.copy(
                lastFullSyncStatus = SyncStatus.FAILED,
                lastSyncFailureTime = Instant.now(),
                lastSyncFailureReason = e.message ?: "Unknown initial sync error"
            )
            syncMetadataRepository.saveSyncMetadata(failedMetadata)
            throw e
        }
    }

    private suspend fun runIncrementalSync(category: String, metadata: SyncMetadata) {
        val token = metadata.changesToken ?: return
        val now = Instant.now()

        try {
            var currentToken = token
            var hasMore = true

            while (hasMore) {
                val result = healthRepository.getChanges(category, currentToken)

                // Process changes
                if (result.upsertedRecords.isNotEmpty()) {
                    persistUpsertedRecords(result.upsertedRecords)
                }
                if (result.deletedIds.isNotEmpty()) {
                    healthRepository.deleteRecords(result.deletedIds)
                }

                currentToken = result.nextChangesToken
                hasMore = result.hasMore
            }

            // Save updated metadata
            val updatedMetadata = metadata.copy(
                changesToken = currentToken,
                lastIncrementalSyncTime = now,
                lastSyncFailureTime = null,
                lastSyncFailureReason = null
            )
            syncMetadataRepository.saveSyncMetadata(updatedMetadata)
        } catch (e: Exception) {
            // Token recovery flow
            if (isTokenExpiredException(e)) {
                runTokenRecoverySync(category, metadata)
            } else {
                crashReporter.logNonFatal(e, "Incremental sync failed for category $category")
                val failedMetadata = metadata.copy(
                    lastSyncFailureTime = Instant.now(),
                    lastSyncFailureReason = e.message ?: "Incremental sync error"
                )
                syncMetadataRepository.saveSyncMetadata(failedMetadata)
                throw e
            }
        }
    }

    private suspend fun runTokenRecoverySync(category: String, metadata: SyncMetadata) {
        val lastSync = metadata.lastIncrementalSyncTime ?: Instant.now().minus(30, ChronoUnit.DAYS)
        val now = Instant.now()

        try {
            // Retrieve fresh token first
            val freshToken = healthRepository.getChangesToken(category)

            // Fetch and persist time-based changes since last sync
            fetchAndPersistRecords(category, lastSync, now)

            // Save metadata with fresh token
            val recoveredMetadata = metadata.copy(
                changesToken = freshToken,
                lastIncrementalSyncTime = now,
                lastSyncFailureTime = null,
                lastSyncFailureReason = null
            )
            syncMetadataRepository.saveSyncMetadata(recoveredMetadata)
        } catch (e: Exception) {
            crashReporter.logNonFatal(e, "Recovery sync failed for category $category")
            val failedMetadata = metadata.copy(
                lastSyncFailureTime = Instant.now(),
                lastSyncFailureReason = "Recovery Sync Failed: ${e.message}"
            )
            syncMetadataRepository.saveSyncMetadata(failedMetadata)
            throw e
        }
    }

    private suspend fun syncHeartRateInChunks(start: Instant, end: Instant) = coroutineScope {
        // 1. Prioritize recent data (last 30 days) for immediate user value
        val thirtyDaysAgo = end.minus(30, ChronoUnit.DAYS)
        val recentStart = if (start.isAfter(thirtyDaysAgo)) start else thirtyDaysAgo

        healthRepository.syncHeartRateRecords(recentStart, end)

        // 2. If we have more history to fetch, do it in parallel chunks of 30 days
        if (start.isBefore(recentStart)) {
            val chunks = mutableListOf<Pair<Instant, Instant>>()
            var currentEnd = recentStart
            while (currentEnd.isAfter(start)) {
                val currentStart = currentEnd.minus(30, ChronoUnit.DAYS).let { 
                    if (it.isBefore(start)) start else it 
                }
                chunks.add(currentStart to currentEnd)
                currentEnd = currentStart
            }

            // Execute historical chunks in parallel to speed up the initial catch-up
            chunks.map { (cStart, cEnd) ->
                async { healthRepository.syncHeartRateRecords(cStart, cEnd) }
            }.awaitAll()
        }
    }

    private suspend fun fetchAndPersistRecords(category: String, start: Instant, end: Instant) {
        when (category.lowercase()) {
            "steps" -> {
                val records = healthRepository.fetchStepsFromHealthConnect(start, end)
                healthRepository.insertSteps(records)
            }

            "weight" -> {
                val weightRecords = healthRepository.fetchWeightFromHealthConnect(start, end)
                healthRepository.insertWeight(weightRecords)
                val bodyFatRecords = healthRepository.fetchBodyFatFromHealthConnect(start, end)
                healthRepository.insertBodyFat(bodyFatRecords)
            }

            "sleep" -> {
                val records = healthRepository.fetchSleepFromHealthConnect(start, end)
                healthRepository.insertSleep(records)
            }

            "heart_rate" -> {
                healthRepository.syncHeartRateRecords(start, end)
            }

            "calories" -> {
                val records = healthRepository.fetchCaloriesFromHealthConnect(start, end)
                healthRepository.insertCalories(records)
            }

            "activity" -> {
                val records = healthRepository.fetchExerciseFromHealthConnect(start, end)
                healthRepository.insertExercise(records)
            }
        }
    }

    private suspend fun persistUpsertedRecords(records: List<HealthRecord>) {
        // Group by type and batch insert
        val steps = mutableListOf<HealthRecord.Steps>()
        val weights = mutableListOf<HealthRecord.Weight>()
        val bodyFats = mutableListOf<HealthRecord.BodyFat>()
        val sleeps = mutableListOf<HealthRecord.Sleep>()
        val heartRates = mutableListOf<HealthRecord.HeartRate>()
        val calories = mutableListOf<HealthRecord.Calories>()
        val activities = mutableListOf<HealthRecord.ExerciseActivity>()

        records.forEach { record ->
            when (record) {
                is HealthRecord.Steps -> steps.add(record)
                is HealthRecord.Weight -> weights.add(record)
                is HealthRecord.BodyFat -> bodyFats.add(record)
                is HealthRecord.Sleep -> sleeps.add(record)
                is HealthRecord.HeartRate -> heartRates.add(record)
                is HealthRecord.Calories -> calories.add(record)
                is HealthRecord.ExerciseActivity -> activities.add(record)
            }
        }

        if (steps.isNotEmpty()) healthRepository.insertSteps(steps)
        if (weights.isNotEmpty()) healthRepository.insertWeight(weights)
        if (bodyFats.isNotEmpty()) healthRepository.insertBodyFat(bodyFats)
        if (sleeps.isNotEmpty()) healthRepository.insertSleep(sleeps)
        if (heartRates.isNotEmpty()) healthRepository.insertHeartRate(heartRates)
        if (calories.isNotEmpty()) healthRepository.insertCalories(calories)
        if (activities.isNotEmpty()) healthRepository.insertExercise(activities)
    }

    internal companion object {
        const val STEPS_CATEGORY = "steps"
        const val CALORIES_CATEGORY = "calories"
    }

    private fun isTokenExpiredException(e: Exception): Boolean {
        // Health Connect throws specific exceptions or messages when token is expired/invalid.
        val msg = e.message ?: ""
        return msg.contains("token", ignoreCase = true) ||
                msg.contains("expired", ignoreCase = true) ||
                msg.contains("invalid", ignoreCase = true)
    }
}
