package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncReport
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import com.ruizurraca.healthmanager.core.testing.TestDates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakeSyncRepository : SyncRepository {
    override val status = MutableStateFlow<SyncStatus>(SyncStatus.Idle(lastSuccessAt = null))
    val typeStates = MutableStateFlow<Map<HealthDataType, TypeSyncState>>(emptyMap())
    val syncCalls = mutableListOf<SyncTrigger>()
    var report: SyncReport = SyncReport(SyncTrigger.MANUAL, TestDates.NOW, TestDates.NOW, emptyMap())

    /** When set, `sync` throws it after recording the call, so failure paths are testable. */
    var failWith: Throwable? = null

    override fun observeTypeStates(): Flow<Map<HealthDataType, TypeSyncState>> = typeStates

    override suspend fun sync(trigger: SyncTrigger): SyncReport {
        syncCalls += trigger
        failWith?.let { throw it }
        return report
    }
}
