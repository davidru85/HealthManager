package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HistoryDepth
import com.ruizurraca.healthmanager.core.model.HistoryDepthState
import kotlinx.coroutines.flow.Flow

/**
 * How far each type's list shows and how far it has been imported (ADR-032), plus the one answer the
 * user has given about history access.
 *
 * [requested] and [loaded] may differ while a load runs; [loaded] is what the screen reads.
 */
interface HistoryDepthStore {
    fun observe(type: HealthDataType): Flow<HistoryDepthState>

    suspend fun get(type: HealthDataType): HistoryDepthState

    suspend fun setRequested(
        type: HealthDataType,
        depth: HistoryDepth,
    )

    suspend fun setLoaded(
        type: HealthDataType,
        depth: HistoryDepth,
    )

    /** True once the user denied history access from "Load more" (P15-09). */
    fun observeAccessDeclined(): Flow<Boolean>

    suspend fun setAccessDeclined()

    suspend fun clear(type: HealthDataType)
}
