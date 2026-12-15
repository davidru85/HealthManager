package com.ruizurraca.healthmanager.core.data.work

import com.ruizurraca.healthmanager.core.database.dao.SyncStateDao
import java.time.Instant

/**
 * Reads the newest success straight from Room. The worker must not depend on the coordinator's
 * `StateFlow`: a fresh process has never run the coordinator, so its status is `Idle(null)` while
 * the database knows the real last success.
 */
fun interface LastSyncSuccessReader {
    suspend fun latestSuccessAt(): Instant?
}

/** The production reader: straight from Room, because a fresh process has run no coordinator. */
class RoomLastSyncSuccessReader(
    private val syncStateDao: SyncStateDao,
) : LastSyncSuccessReader {
    override suspend fun latestSuccessAt(): Instant? = syncStateDao.latestSuccessAtEpochMs()?.let(Instant::ofEpochMilli)
}
