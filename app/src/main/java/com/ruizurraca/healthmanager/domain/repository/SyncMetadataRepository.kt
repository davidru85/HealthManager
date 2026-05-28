package com.ruizurraca.healthmanager.domain.repository

import com.ruizurraca.healthmanager.domain.model.SyncMetadata
import kotlinx.coroutines.flow.Flow

interface SyncMetadataRepository {
    fun getSyncMetadataFlow(category: String): Flow<SyncMetadata?>
    suspend fun getSyncMetadata(category: String): SyncMetadata?
    suspend fun saveSyncMetadata(metadata: SyncMetadata)
    suspend fun clearSyncMetadata(category: String)
}
