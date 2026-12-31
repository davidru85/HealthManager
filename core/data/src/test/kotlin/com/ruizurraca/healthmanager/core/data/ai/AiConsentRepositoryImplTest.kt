package com.ruizurraca.healthmanager.core.data.ai

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.ruizurraca.healthmanager.core.data.settings.SettingsRepositoryImpl
import com.ruizurraca.healthmanager.core.domain.ai.AI_CONSENT_VERSION
import com.ruizurraca.healthmanager.core.model.ai.AiConsent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AiConsentRepositoryImplTest {
    private val now = Instant.parse("2026-12-31T12:00:00Z")
    private val store =
        object : DataStore<Preferences> {
            private val state = MutableStateFlow(emptyPreferences())

            override val data: Flow<Preferences> = state

            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
                val next = transform(state.value)
                state.value = next
                return next
            }
        }
    private val repository = AiConsentRepositoryImpl(store, Clock.fixed(now, ZoneOffset.UTC))

    @Test
    fun `given no stored consent then the flow emits null`() =
        runTest {
            assertNull(repository.consent.first())
        }

    @Test
    fun `given grant then version and time come from the clock`() =
        runTest {
            repository.grant()

            assertEquals(AiConsent(AI_CONSENT_VERSION, now), repository.consent.first())
        }

    @Test
    fun `given revoke then null`() =
        runTest {
            repository.grant()
            repository.revoke()

            assertNull(repository.consent.first())
        }

    @Test
    fun `given the settings are wiped then the consent goes with them`() =
        runTest {
            repository.grant()

            SettingsRepositoryImpl(store).resetToDefaults()

            assertNull(repository.consent.first())
        }
}
