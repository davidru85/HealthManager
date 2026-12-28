package com.ruizurraca.healthmanager.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.ruizurraca.healthmanager.core.domain.repository.HistoryDepthStore
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HistoryDepth
import com.ruizurraca.healthmanager.core.model.HistoryDepthState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * The per-type depth (ADR-032) on the `settings` DataStore, plus the one `history_access_declined`
 * flag. An install coming from ADR-030 keeps the year its flagged types already imported: the old
 * `full_history_types` set is read as the depth.
 */
class HistoryDepthPreferences
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) : HistoryDepthStore {
        override fun observe(type: HealthDataType): Flow<HistoryDepthState> = dataStore.data.map { read(it, type) }

        override suspend fun get(type: HealthDataType): HistoryDepthState = read(dataStore.data.first(), type)

        override suspend fun setRequested(
            type: HealthDataType,
            depth: HistoryDepth,
        ) {
            dataStore.edit { it[stringPreferencesKey(requestedKey(type))] = depth.name }
        }

        override suspend fun setLoaded(
            type: HealthDataType,
            depth: HistoryDepth,
        ) {
            dataStore.edit { it[stringPreferencesKey(loadedKey(type))] = depth.name }
        }

        override fun observeAccessDeclined(): Flow<Boolean> = dataStore.data.map { it[DECLINED] ?: false }

        override suspend fun setAccessDeclined() {
            dataStore.edit { it[DECLINED] = true }
        }

        override suspend fun clear(type: HealthDataType) {
            dataStore.edit {
                it.remove(stringPreferencesKey(requestedKey(type)))
                it.remove(stringPreferencesKey(loadedKey(type)))
                it[LEGACY_FULL_HISTORY] = it[LEGACY_FULL_HISTORY].orEmpty() - type.name
            }
        }

        private fun read(
            preferences: Preferences,
            type: HealthDataType,
        ): HistoryDepthState {
            val legacy =
                preferences[LEGACY_FULL_HISTORY].orEmpty().contains(type.name)
            val fallback = if (legacy) HistoryDepth.ONE_YEAR else HistoryDepth.THIRTY_DAYS
            val requested = preferences[stringPreferencesKey(requestedKey(type))]?.toDepth() ?: fallback
            val loaded = preferences[stringPreferencesKey(loadedKey(type))]?.toDepth() ?: fallback
            return HistoryDepthState(requested = requested, loaded = loaded)
        }

        private fun String.toDepth(): HistoryDepth? = HistoryDepth.entries.firstOrNull { it.name == this }

        private fun requestedKey(type: HealthDataType) = "${SettingsKeys.HISTORY_DEPTH_REQUESTED}${type.name}"

        private fun loadedKey(type: HealthDataType) = "${SettingsKeys.HISTORY_DEPTH_LOADED}${type.name}"

        private companion object {
            val DECLINED = booleanPreferencesKey(SettingsKeys.HISTORY_ACCESS_DECLINED)
            val LEGACY_FULL_HISTORY = stringSetPreferencesKey(SettingsKeys.FULL_HISTORY_TYPES)
        }
    }
