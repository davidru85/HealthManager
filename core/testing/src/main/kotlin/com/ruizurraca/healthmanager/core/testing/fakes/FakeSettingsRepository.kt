package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.model.AppSettings
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.UnitSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

class FakeSettingsRepository : SettingsRepository {
    val state = MutableStateFlow(AppSettings())
    var resetCalls = 0

    override val settings: Flow<AppSettings> = state

    override suspend fun setSyncInterval(interval: Duration) {
        state.value = state.value.copy(syncInterval = interval)
    }

    override suspend fun setHistoryRange(range: Duration) {
        state.value = state.value.copy(historyRange = range)
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        state.value = state.value.copy(onboardingCompleted = completed)
    }

    override suspend fun addPendingRevocationPrompt(type: HealthDataType) {
        state.value = state.value.copy(pendingRevocationPrompts = state.value.pendingRevocationPrompts + type)
    }

    override suspend fun clearPendingRevocationPrompt(type: HealthDataType) {
        state.value = state.value.copy(pendingRevocationPrompts = state.value.pendingRevocationPrompts - type)
    }

    override suspend fun setLastReminderAt(at: Instant?) {
        state.value = state.value.copy(lastReminderAt = at)
    }

    override suspend fun setUnitsOverride(units: UnitSystem?) {
        state.value = state.value.copy(unitsOverride = units)
    }

    var lastGrantedTypes: Set<HealthDataType> = emptySet()

    override suspend fun setLastGrantedTypes(types: Set<HealthDataType>) {
        lastGrantedTypes = types
    }

    override suspend fun lastGrantedTypes(): Set<HealthDataType> = lastGrantedTypes

    private val cursors = mutableMapOf<HealthDataType, LocalDate?>()
    private var backfillDone = false

    override suspend fun hourlyBackfillCursor(type: HealthDataType): LocalDate? = cursors[type]

    override suspend fun setHourlyBackfillCursor(
        type: HealthDataType,
        date: LocalDate?,
    ) {
        cursors[type] = date
    }

    override suspend fun hourlyBackfillDone(): Boolean = backfillDone

    override suspend fun setHourlyBackfillDone(done: Boolean) {
        backfillDone = done
    }

    override suspend fun resetToDefaults() {
        resetCalls += 1
        cursors.clear()
        backfillDone = false
        state.value = AppSettings()
    }
}
