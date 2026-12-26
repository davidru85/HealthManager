package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.HealthDataType

/** The types whose full history the user has asked for by opening their list (ADR-030). */
interface FullHistoryStore {
    suspend fun fullHistoryTypes(): Set<HealthDataType>

    suspend fun addFullHistoryType(type: HealthDataType)

    suspend fun removeFullHistoryType(type: HealthDataType)
}
