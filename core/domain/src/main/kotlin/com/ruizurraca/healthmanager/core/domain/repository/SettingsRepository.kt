package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.AppSettings
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.UnitSystem
import kotlinx.coroutines.flow.Flow
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

interface SettingsRepository {
    val settings: Flow<AppSettings>

    suspend fun setSyncInterval(interval: Duration)

    suspend fun setHistoryRange(range: Duration)

    suspend fun setOnboardingCompleted(completed: Boolean)

    suspend fun addPendingRevocationPrompt(type: HealthDataType)

    suspend fun clearPendingRevocationPrompt(type: HealthDataType)

    suspend fun setLastReminderAt(at: Instant?)

    suspend fun setUnitsOverride(units: UnitSystem?)

    /**
     * The types that held a grant the last time permissions were checked. Persisted so a revocation
     * made while the app was dead is still noticed on the next launch; an in-memory snapshot is null
     * after a restart and the revocation was silently missed.
     */
    suspend fun setLastGrantedTypes(types: Set<HealthDataType>)

    suspend fun lastGrantedTypes(): Set<HealthDataType>

    /**
     * The oldest local date the one-shot hourly backfill has already covered for [type], or null
     * when it has not completed a chunk yet. App state, not a preference the Settings screen shows;
     * `resetToDefaults()` clears it with the wipe.
     */
    suspend fun hourlyBackfillCursor(type: HealthDataType): LocalDate?

    suspend fun setHourlyBackfillCursor(
        type: HealthDataType,
        date: LocalDate?,
    )

    suspend fun hourlyBackfillDone(): Boolean

    suspend fun setHourlyBackfillDone(done: Boolean)

    /** Resets every key to its default; used by the wipe (P9-03). */
    suspend fun resetToDefaults()
}
