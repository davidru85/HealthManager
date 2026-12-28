package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.LocalDate

/** The last local day on which the previous-30-days pass already ran for a type (ADR-031). */
interface RecentReadStore {
    suspend fun lastReadOn(type: HealthDataType): LocalDate?

    suspend fun setLastReadOn(
        type: HealthDataType,
        date: LocalDate,
    )

    suspend fun clear(type: HealthDataType)
}
