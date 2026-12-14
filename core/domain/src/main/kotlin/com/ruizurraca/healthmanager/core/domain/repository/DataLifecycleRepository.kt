package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.HealthDataType

enum class WipeResult { SUCCESS, FAILURE }

interface DataLifecycleRepository {
    suspend fun wipeAllLocalData(): WipeResult

    suspend fun deleteLocalData(type: HealthDataType)
}
