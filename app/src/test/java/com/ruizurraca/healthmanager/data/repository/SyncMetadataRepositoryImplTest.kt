package com.ruizurraca.healthmanager.data.repository

import com.ruizurraca.healthmanager.data.database.SyncMetadataDao
import com.ruizurraca.healthmanager.data.database.toEntity
import com.ruizurraca.healthmanager.domain.model.SyncMetadata
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class SyncMetadataRepositoryImplTest {

    private val dao: SyncMetadataDao = mockk(relaxed = true)
    private val repository = SyncMetadataRepositoryImpl(dao)

    private val metadata = SyncMetadata(
        category = "steps",
        lastFullSyncStatus = SyncMetadata.SyncStatus.COMPLETED,
        fullSyncStartBoundary = Instant.parse("2026-05-15T10:00:00Z"),
        fullSyncEndBoundary = null,
        lastImportedTimeWindow = null,
        changesToken = "token",
        lastIncrementalSyncTime = null,
        lastSyncFailureTime = null,
        lastSyncFailureReason = null
    )

    @Test
    fun getSyncMetadataMapsEntityToDomain() = runTest {
        coEvery { dao.getSyncMetadata("steps") } returns metadata.toEntity()

        assertEquals(metadata, repository.getSyncMetadata("steps"))
    }

    @Test
    fun getSyncMetadataReturnsNullWhenAbsent() = runTest {
        coEvery { dao.getSyncMetadata("steps") } returns null

        assertEquals(null, repository.getSyncMetadata("steps"))
    }

    @Test
    fun getSyncMetadataFlowMapsEntityToDomain() = runTest {
        every { dao.getSyncMetadataFlow("steps") } returns flowOf(metadata.toEntity())

        assertEquals(metadata, repository.getSyncMetadataFlow("steps").first())
    }

    @Test
    fun saveSyncMetadataDelegatesToDaoWithEntity() = runTest {
        repository.saveSyncMetadata(metadata)

        coVerify { dao.saveSyncMetadata(metadata.toEntity()) }
    }

    @Test
    fun clearSyncMetadataDelegatesToDao() = runTest {
        repository.clearSyncMetadata("steps")

        coVerify { dao.clearSyncMetadata("steps") }
    }
}
