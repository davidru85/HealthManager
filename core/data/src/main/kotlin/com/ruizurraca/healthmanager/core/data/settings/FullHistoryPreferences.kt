package com.ruizurraca.healthmanager.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.ruizurraca.healthmanager.core.domain.repository.FullHistoryStore
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * The per-type full-history flag of ADR-030, on the `settings` DataStore. It is a separate class from
 * `SettingsRepositoryImpl` so that class stays under the function threshold, and so the flag has one
 * owner when the wipe clears it.
 */
class FullHistoryPreferences
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) : FullHistoryStore {
        override suspend fun fullHistoryTypes(): Set<HealthDataType> =
            dataStore.data
                .first()[FULL_HISTORY]
                .orEmpty()
                .mapNotNull { name -> HealthDataType.entries.firstOrNull { it.name == name } }
                .toSet()

        override suspend fun addFullHistoryType(type: HealthDataType) {
            dataStore.edit { it[FULL_HISTORY] = it[FULL_HISTORY].orEmpty() + type.name }
        }

        override suspend fun removeFullHistoryType(type: HealthDataType) {
            dataStore.edit { it[FULL_HISTORY] = it[FULL_HISTORY].orEmpty() - type.name }
        }

        private companion object {
            val FULL_HISTORY = stringSetPreferencesKey(SettingsKeys.FULL_HISTORY_TYPES)
        }
    }
