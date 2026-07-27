package com.ruizurraca.healthmanager.domain.usecase

import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.model.SyncChangesResult
import com.ruizurraca.healthmanager.domain.model.SyncMetadata
import com.ruizurraca.healthmanager.domain.repository.HealthRepository
import com.ruizurraca.healthmanager.domain.repository.SyncMetadataRepository
import com.ruizurraca.healthmanager.domain.repository.CrashReporter
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class SyncHealthDataUseCaseTest {

    private val healthRepository: HealthRepository = mockk(relaxed = true)
    private val syncMetadataRepository: SyncMetadataRepository = mockk(relaxed = true)
    private val crashReporter: CrashReporter = mockk(relaxed = true)
    private val logStepsDiagnostics: LogStepsDiagnosticsUseCase = mockk(relaxed = true)

    private val useCase = SyncHealthDataUseCase(
        healthRepository,
        syncMetadataRepository,
        crashReporter,
        logStepsDiagnostics
    )

    @Test
    fun syncCategoryWhenFullSyncNotCompletedRunsInitialSync() = runBlocking {
        coEvery { syncMetadataRepository.getSyncMetadata("steps") } returns null
        coEvery { healthRepository.getChangesToken("steps") } returns "token_123"
        coEvery { healthRepository.fetchStepsFromHealthConnect(any(), any()) } returns emptyList()

        val result = useCase.syncCategory("steps", hasHistoryPermission = false)

        assertTrue(result.isSuccess)
        coVerify { syncMetadataRepository.saveSyncMetadata(match { it.lastFullSyncStatus == SyncMetadata.SyncStatus.IN_PROGRESS }) }
        coVerify { syncMetadataRepository.saveSyncMetadata(match { it.lastFullSyncStatus == SyncMetadata.SyncStatus.COMPLETED && it.changesToken == "token_123" }) }
    }

    @Test
    fun incrementalSyncProcessesUpsertsAndDeletes() = runBlocking {
        coEvery { syncMetadataRepository.getSyncMetadata("steps") } returns completedMetadata()
        coEvery { healthRepository.getChanges("steps", "tok") } returns SyncChangesResult(
            upsertedRecords = listOf(HealthRecord.Steps("s1", instant, "pkg", instant, instant, 100)),
            deletedIds = listOf("del1"),
            nextChangesToken = "tok2",
            hasMore = false
        )

        val result = useCase.syncCategory("steps", hasHistoryPermission = true)

        assertTrue(result.isSuccess)
        coVerify { healthRepository.insertSteps(match { it.size == 1 }) }
        coVerify { healthRepository.deleteRecords(listOf("del1")) }
        coVerify { syncMetadataRepository.saveSyncMetadata(match { it.changesToken == "tok2" }) }
    }

    @Test
    fun expiredTokenTriggersRecoverySync() = runBlocking {
        coEvery { syncMetadataRepository.getSyncMetadata("steps") } returns completedMetadata()
        coEvery { healthRepository.getChanges("steps", "tok") } throws RuntimeException("Changes token expired")
        coEvery { healthRepository.getChangesToken("steps") } returns "fresh_token"
        coEvery { healthRepository.fetchStepsFromHealthConnect(any(), any()) } returns emptyList()

        val result = useCase.syncCategory("steps", hasHistoryPermission = true)

        assertTrue(result.isSuccess)
        coVerify {
            syncMetadataRepository.saveSyncMetadata(
                match { it.changesToken == "fresh_token" && it.lastSyncFailureReason == null }
            )
        }
    }

    @Test
    fun nonTokenFailureSavesFailureAndRethrows() = runBlocking {
        coEvery { syncMetadataRepository.getSyncMetadata("steps") } returns completedMetadata()
        coEvery { healthRepository.getChanges("steps", "tok") } throws RuntimeException("Network unreachable")

        val result = useCase.syncCategory("steps", hasHistoryPermission = true)

        assertTrue(result.isFailure)
        coVerify {
            syncMetadataRepository.saveSyncMetadata(
                match { it.lastSyncFailureReason?.contains("Network") == true }
            )
        }
    }

    private fun completedMetadata() = SyncMetadata(
        category = "steps",
        lastFullSyncStatus = SyncMetadata.SyncStatus.COMPLETED,
        fullSyncStartBoundary = instant,
        fullSyncEndBoundary = instant,
        lastImportedTimeWindow = instant,
        changesToken = "tok",
        lastIncrementalSyncTime = instant,
        lastSyncFailureTime = null,
        lastSyncFailureReason = null
    )

    private companion object {
        val instant: Instant = Instant.parse("2026-05-15T10:00:00Z")
    }
}
