package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.HealthDataType

/** The last local day on which the previous-30-days pass already ran for a type (ADR-031). */
interface RecentReadStore {
    suspend fun lastReadOn(type: com.ruizurraca.healthmanager.core.model.HealthDataType): java.time.LocalDate?

    suspend fun setLastReadOn(
        type: com.ruizurraca.healthmanager.core.model.HealthDataType,
        date: java.time.LocalDate,
    )

    suspend fun clear(type: com.ruizurraca.healthmanager.core.model.HealthDataType)
}

/** The types whose full history the user has asked for by opening their list (ADR-030). */
interface FullHistoryStore {
    suspend fun fullHistoryTypes(): Set<HealthDataType>

    suspend fun addFullHistoryType(type: HealthDataType)

    suspend fun removeFullHistoryType(type: HealthDataType)
}
