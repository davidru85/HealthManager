package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.AppSettings
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.UnitSystem
import kotlinx.coroutines.flow.Flow
import java.time.Duration
import java.time.Instant

interface SettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun setSyncInterval(interval: Duration)

    suspend fun setHistoryRange(range: Duration)

    suspend fun setOnboardingCompleted(completed: Boolean)

    suspend fun addPendingRevocationPrompt(type: HealthDataType)

    suspend fun clearPendingRevocationPrompt(type: HealthDataType)

    suspend fun setLastReminderAt(at: Instant?)

    suspend fun setUnitsOverride(units: UnitSystem?)

    /** Resets every key to its default; used by the wipe (P9-03). */
    suspend fun resetToDefaults()
}
