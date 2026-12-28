package com.ruizurraca.healthmanager.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ruizurraca.healthmanager.core.domain.repository.RecentReadStore
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import javax.inject.Inject

/**
 * The day the previous-30-days pass last ran for a type (ADR-031), on the same `settings` DataStore
 * as the rest. ISO `yyyy-MM-dd`, one key per type, so a corrupted value for one type cannot hide
 * another's.
 */
class RecentReadPreferences
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) : RecentReadStore {
        override suspend fun lastReadOn(type: HealthDataType): LocalDate? =
            dataStore.data.first()[key(type)]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

        override suspend fun setLastReadOn(
            type: HealthDataType,
            date: LocalDate,
        ) {
            dataStore.edit { it[key(type)] = date.toString() }
        }

        override suspend fun clear(type: HealthDataType) {
            dataStore.edit { it.remove(key(type)) }
        }

        private fun key(type: HealthDataType) = stringPreferencesKey("${SettingsKeys.RECENT_READ_ON}${type.name}")
    }
