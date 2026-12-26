package com.ruizurraca.healthmanager.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.ruizurraca.healthmanager.core.domain.repository.FullHistoryStore
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.model.AppSettings
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.UnitSystem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

class SettingsRepositoryImpl
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) : SettingsRepository,
        LegacyCleanupFlag,
        FullHistoryStore {
        override val settings: Flow<AppSettings> = dataStore.data.map { it.toSettings() }

        override suspend fun setSyncInterval(interval: Duration) {
            val minutes = interval.toMinutes()
            require(minutes >= SettingsKeys.MIN_SYNC_INTERVAL_MINUTES) {
                "syncInterval must be at least ${SettingsKeys.MIN_SYNC_INTERVAL_MINUTES} minutes, was $minutes"
            }
            dataStore.edit { it[SYNC_INTERVAL] = minutes }
        }

        override suspend fun setHistoryRange(range: Duration) {
            val days = range.toDays()
            require(days >= SettingsKeys.MIN_HISTORY_RANGE_DAYS) {
                "historyRange must be at least ${SettingsKeys.MIN_HISTORY_RANGE_DAYS} days, was $days"
            }
            dataStore.edit { it[HISTORY_RANGE] = days }
        }

        override suspend fun setOnboardingCompleted(completed: Boolean) {
            dataStore.edit { it[ONBOARDING_COMPLETED] = completed }
        }

        override suspend fun addPendingRevocationPrompt(type: HealthDataType) {
            dataStore.edit { preferences ->
                preferences[PENDING_PROMPTS] = preferences[PENDING_PROMPTS].orEmpty() + type.name
            }
        }

        override suspend fun clearPendingRevocationPrompt(type: HealthDataType) {
            dataStore.edit { preferences ->
                preferences[PENDING_PROMPTS] = preferences[PENDING_PROMPTS].orEmpty() - type.name
            }
        }

        override suspend fun setLastReminderAt(at: Instant?) {
            dataStore.edit { preferences ->
                if (at == null) preferences.remove(LAST_REMINDER) else preferences[LAST_REMINDER] = at.toEpochMilli()
            }
        }

        /** Read by the access repository before it decides what was revoked. */
        override suspend fun lastGrantedTypes(): Set<HealthDataType> =
            dataStore.data
                .first()[LAST_GRANTED]
                .orEmpty()
                .mapNotNull { name ->
                    HealthDataType.entries.firstOrNull { it.name == name }
                }.toSet()

        override suspend fun setLastGrantedTypes(types: Set<HealthDataType>) {
            dataStore.edit { it[LAST_GRANTED] = types.map { type -> type.name }.toSet() }
        }

        override suspend fun setUnitsOverride(units: UnitSystem?) {
            dataStore.edit { preferences ->
                if (units == null) preferences.remove(UNITS) else preferences[UNITS] = units.name
            }
        }

        /**
         * The cursor is the oldest local date a chunk has already covered. Steps and calories carry
         * their own cursor because they are two independent tables with different `[Q7]` windows.
         */
        override suspend fun hourlyBackfillCursor(type: HealthDataType): LocalDate? {
            val key = cursorKey(type) ?: return null
            return dataStore.data.first()[key]?.let(LocalDate::parse)
        }

        override suspend fun setHourlyBackfillCursor(
            type: HealthDataType,
            date: LocalDate?,
        ) {
            val key = cursorKey(type) ?: return
            dataStore.edit { preferences ->
                if (date == null) preferences.remove(key) else preferences[key] = date.toString()
            }
        }

        override suspend fun hourlyBackfillDone(): Boolean = dataStore.data.first()[BACKFILL_DONE] == true

        override suspend fun setHourlyBackfillDone(done: Boolean) {
            dataStore.edit { it[BACKFILL_DONE] = done }
        }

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

        override suspend fun resetToDefaults() {
            dataStore.edit { preferences ->
                val cleanupDone = preferences[LEGACY_CLEANUP_DONE]
                preferences.clear()
                preferences[LEGACY_CLEANUP_DONE] = cleanupDone ?: false
            }
        }

        override suspend fun isDone(): Boolean = dataStore.data.first()[LEGACY_CLEANUP_DONE] == true

        override suspend fun setDone() {
            dataStore.edit { it[LEGACY_CLEANUP_DONE] = true }
        }

        private fun Preferences.toSettings(): AppSettings {
            val intervalMinutes =
                this[SYNC_INTERVAL]?.takeIf { it >= SettingsKeys.MIN_SYNC_INTERVAL_MINUTES }
                    ?: SettingsKeys.DEFAULT_SYNC_INTERVAL_MINUTES
            val historyDays =
                this[HISTORY_RANGE]?.takeIf { it >= SettingsKeys.MIN_HISTORY_RANGE_DAYS }
                    ?: SettingsKeys.DEFAULT_HISTORY_RANGE_DAYS
            return AppSettings(
                syncInterval = Duration.ofMinutes(intervalMinutes),
                historyRange = Duration.ofDays(historyDays),
                onboardingCompleted = this[ONBOARDING_COMPLETED] ?: false,
                pendingRevocationPrompts =
                    this[PENDING_PROMPTS]
                        .orEmpty()
                        .mapNotNull { name -> HealthDataType.entries.firstOrNull { it.name == name } }
                        .toSet(),
                lastReminderAt = this[LAST_REMINDER]?.let(Instant::ofEpochMilli),
                unitsOverride = this[UNITS]?.let { name -> UnitSystem.entries.firstOrNull { it.name == name } },
            )
        }

        private companion object {
            val SYNC_INTERVAL = longPreferencesKey(SettingsKeys.SYNC_INTERVAL_MINUTES)
            val HISTORY_RANGE = longPreferencesKey(SettingsKeys.HISTORY_RANGE_DAYS)
            val ONBOARDING_COMPLETED = booleanPreferencesKey(SettingsKeys.ONBOARDING_COMPLETED)
            val PENDING_PROMPTS = stringSetPreferencesKey(SettingsKeys.PENDING_REVOCATION_PROMPTS)
            val LAST_REMINDER = longPreferencesKey(SettingsKeys.LAST_REMINDER_AT_EPOCH_MS)
            val UNITS = stringPreferencesKey(SettingsKeys.UNITS_OVERRIDE)
            val LEGACY_CLEANUP_DONE = booleanPreferencesKey(SettingsKeys.LEGACY_CLEANUP_DONE)
            val LAST_GRANTED = stringSetPreferencesKey(SettingsKeys.LAST_GRANTED_TYPES)
            val FULL_HISTORY = stringSetPreferencesKey(SettingsKeys.FULL_HISTORY_TYPES)
            val BACKFILL_STEPS = stringPreferencesKey(SettingsKeys.HOURLY_BACKFILL_CURSOR_STEPS)
            val BACKFILL_CALORIES = stringPreferencesKey(SettingsKeys.HOURLY_BACKFILL_CURSOR_CALORIES)
            val BACKFILL_DONE = booleanPreferencesKey(SettingsKeys.HOURLY_BACKFILL_DONE)

            /**
             * Only the two types with an hourly table have a cursor. Asking for any other type is a
             * caller bug, not a reason to invent a key the wipe would have to learn about.
             */
            fun cursorKey(type: HealthDataType): Preferences.Key<String>? =
                when (type) {
                    HealthDataType.STEPS -> BACKFILL_STEPS
                    HealthDataType.CALORIES -> BACKFILL_CALORIES
                    HealthDataType.EXERCISE, HealthDataType.SLEEP, HealthDataType.WEIGHT,
                    HealthDataType.HEART_RATE,
                    -> null
                }
        }
    }
