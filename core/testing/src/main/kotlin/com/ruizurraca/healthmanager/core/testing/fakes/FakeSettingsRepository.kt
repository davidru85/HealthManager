package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.model.AppSettings
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.UnitSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Duration
import java.time.Instant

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

    override suspend fun resetToDefaults() {
        resetCalls += 1
        state.value = AppSettings()
    }
}
