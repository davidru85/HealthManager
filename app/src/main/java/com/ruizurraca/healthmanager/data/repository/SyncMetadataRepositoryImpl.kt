package com.ruizurraca.healthmanager.data.repository

import com.ruizurraca.healthmanager.data.database.SyncMetadataDao
import com.ruizurraca.healthmanager.data.database.toDomain
import com.ruizurraca.healthmanager.data.database.toEntity
import com.ruizurraca.healthmanager.domain.model.SyncMetadata
import com.ruizurraca.healthmanager.domain.repository.SyncMetadataRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncMetadataRepositoryImpl @Inject constructor(
    private val syncMetadataDao: SyncMetadataDao
) : SyncMetadataRepository {
    override fun getSyncMetadataFlow(category: String): Flow<SyncMetadata?> {
        return syncMetadataDao.getSyncMetadataFlow(category).map { it?.toDomain() }
    }

    override suspend fun getSyncMetadata(category: String): SyncMetadata? {
        return syncMetadataDao.getSyncMetadata(category)?.toDomain()
    }

    override suspend fun saveSyncMetadata(metadata: SyncMetadata) {
        syncMetadataDao.saveSyncMetadata(metadata.toEntity())
    }

    override suspend fun clearSyncMetadata(category: String) {
        syncMetadataDao.clearSyncMetadata(category)
    }
}
