package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.HealthDataType

interface HistoryRepository {
    /** Returns at once. The import runs in the application scope and survives the caller (ADR-030). */
    fun requestFullHistory(type: HealthDataType)
}
