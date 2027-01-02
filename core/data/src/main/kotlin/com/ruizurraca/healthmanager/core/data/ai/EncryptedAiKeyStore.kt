package com.ruizurraca.healthmanager.core.data.ai

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ruizurraca.healthmanager.core.data.settings.SettingsKeys
import com.ruizurraca.healthmanager.core.database.key.DecryptionFailedException
import com.ruizurraca.healthmanager.core.database.key.EncryptedBlob
import com.ruizurraca.healthmanager.core.database.key.KeystoreCrypto
import com.ruizurraca.healthmanager.core.domain.ai.AiKeyPreview
import com.ruizurraca.healthmanager.core.domain.ai.AiKeyProvider
import com.ruizurraca.healthmanager.core.domain.ai.AiKeyStore
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Base64
import javax.inject.Inject

/**
 * The reader's own provider keys, encrypted with the app's Keystore key and stored as ciphertext in the `settings`
 * DataStore, so a wipe removes them with the rest and a backup never carries them (ADR-038 step 2).
 *
 * A key that cannot be decrypted, because the Keystore lost it, reads as absent and its ciphertext is dropped: the
 * provider becomes unavailable, never a crash. The on-device provider has no key at all.
 */
class EncryptedAiKeyStore
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
        private val crypto: KeystoreCrypto,
    ) : AiKeyStore,
        AiKeyProvider {
        override val saved: Flow<Map<AiProviderId, AiKeyPreview>> =
            dataStore.data
                .map { preferences ->
                    KEYED
                        .mapNotNull { provider ->
                            preferences[storageKey(provider)]?.let { provider to preview(it) }
                        }.toMap()
                }.distinctUntilChanged()

        override suspend fun key(provider: AiProviderId): String? =
            if (provider == AiProviderId.ON_DEVICE) {
                null
            } else {
                dataStore.data.first()[storageKey(provider)]?.let { decryptOrForget(provider, it) }
            }

        /**
         * The Keystore can lose its key, and a ciphertext it cannot open is worthless: the provider reads as
         * unavailable and the dead ciphertext is dropped, so the next save starts clean.
         */
        private suspend fun decryptOrForget(
            provider: AiProviderId,
            stored: String,
        ): String? =
            try {
                crypto.decrypt(decode(stored)).decodeToString()
            } catch (lost: DecryptionFailedException) {
                forget(provider, lost.javaClass)
                null
            } catch (corrupt: IllegalArgumentException) {
                // A stored value that is not even a blob: the same outcome, and the same record of why.
                forget(provider, corrupt.javaClass)
                null
            }

        override suspend fun save(
            provider: AiProviderId,
            key: String,
        ) {
            val trimmed = key.trim()
            if (provider == AiProviderId.ON_DEVICE) return
            if (trimmed.isEmpty()) {
                delete(provider)
                return
            }
            val blob = crypto.encrypt(trimmed.encodeToByteArray())
            dataStore.edit { it[storageKey(provider)] = encode(blob) }
        }

        override suspend fun delete(provider: AiProviderId) {
            dataStore.edit { it.remove(storageKey(provider)) }
        }

        /**
         * Drops a ciphertext that can no longer be opened, keeping the class of the failure beside the removal so a
         * later investigation can tell a lost Keystore from a corrupt value. Never the key, never any of its bytes.
         */
        private suspend fun forget(
            provider: AiProviderId,
            cause: Class<out Throwable>,
        ) {
            dataStore.edit { preferences ->
                preferences.remove(storageKey(provider))
                preferences[stringPreferencesKey(SettingsKeys.AI_KEY_LOST)] = cause.name
            }
        }

        override suspend fun deleteAll() {
            dataStore.edit { preferences -> KEYED.forEach { preferences.remove(storageKey(it)) } }
        }

        /** Four characters, and only when the key is long enough that they say little about the rest. */
        private fun preview(encoded: String?): AiKeyPreview {
            val plain =
                encoded
                    ?.let { runCatching { crypto.decrypt(decode(it)).decodeToString() }.getOrNull() }
                    ?: return AiKeyPreview(null)
            return AiKeyPreview(if (plain.length >= MIN_FOR_PREVIEW) plain.takeLast(FOUR) else null)
        }

        private fun encode(blob: EncryptedBlob): String {
            val coder = Base64.getEncoder()
            return "${coder.encodeToString(blob.iv)}:${coder.encodeToString(blob.cipherText)}"
        }

        private fun decode(stored: String): EncryptedBlob {
            val separator = stored.indexOf(':')
            require(separator > 0) { "not a stored key" }
            return EncryptedBlob(
                iv = Base64.getDecoder().decode(stored.substring(0, separator)),
                cipherText = Base64.getDecoder().decode(stored.substring(separator + 1)),
            )
        }

        private fun storageKey(provider: AiProviderId) =
            stringPreferencesKey(SettingsKeys.aiKey(provider.name.lowercase()))

        private companion object {
            /** Below this a four-character preview would be most of the key. */
            const val MIN_FOR_PREVIEW = 12

            /** How many tail characters a preview may show. */
            const val FOUR = 4

            val KEYED = AiProviderId.entries.filter { it != AiProviderId.ON_DEVICE }
        }
    }
