package com.ruizurraca.healthmanager.core.data.ai

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import com.ruizurraca.healthmanager.core.data.settings.SettingsKeys
import com.ruizurraca.healthmanager.core.domain.ai.AI_CONSENT_VERSION
import com.ruizurraca.healthmanager.core.domain.ai.AiConsentRepository
import com.ruizurraca.healthmanager.core.model.ai.AiConsent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

/**
 * The cloud consent (ADR-040) on the `settings` DataStore, so wiping the local data revokes it with the rest
 * of the settings.
 */
class AiConsentRepositoryImpl
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
        private val clock: Clock,
    ) : AiConsentRepository {
        override val consent: Flow<AiConsent?> =
            dataStore.data
                .map { preferences ->
                    val version = preferences[VERSION] ?: return@map null
                    val at = preferences[AT] ?: return@map null
                    AiConsent(version, Instant.ofEpochMilli(at))
                }.distinctUntilChanged()

        override suspend fun grant() {
            dataStore.edit {
                it[VERSION] = AI_CONSENT_VERSION
                it[AT] = clock.millis()
            }
        }

        override suspend fun revoke() {
            dataStore.edit {
                it.remove(VERSION)
                it.remove(AT)
            }
        }

        private companion object {
            val VERSION = intPreferencesKey(SettingsKeys.AI_CONSENT_VERSION)
            val AT = longPreferencesKey(SettingsKeys.AI_CONSENT_AT)
        }
    }
