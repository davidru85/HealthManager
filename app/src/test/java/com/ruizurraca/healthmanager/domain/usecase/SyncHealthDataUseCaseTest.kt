package com.ruizurraca.healthmanager.domain.usecase

import com.ruizurraca.healthmanager.domain.model.SyncMetadata
import com.ruizurraca.healthmanager.domain.repository.HealthRepository
import com.ruizurraca.healthmanager.domain.repository.SyncMetadataRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncHealthDataUseCaseTest {

    private val healthRepository: HealthRepository = mockk(relaxed = true)
    private val syncMetadataRepository: SyncMetadataRepository = mockk(relaxed = true)

    private val useCase = SyncHealthDataUseCase(healthRepository, syncMetadataRepository)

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
}
