package com.ruizurraca.healthmanager.core.data.ai

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.ruizurraca.healthmanager.core.data.settings.SettingsKeys
import com.ruizurraca.healthmanager.core.database.key.DecryptionFailedException
import com.ruizurraca.healthmanager.core.database.key.EncryptedBlob
import com.ruizurraca.healthmanager.core.database.key.KeystoreCrypto
import com.ruizurraca.healthmanager.core.domain.ai.AiKeyPreview
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A reversible stand-in for the Keystore: it records the plaintext it was handed so a test can prove the
 * DataStore never held it, and it can be told to lose its key the way a wiped Keystore does.
 */
private class RecordingCrypto : KeystoreCrypto {
    val encrypted = mutableListOf<String>()
    private var working = true
    private var next = 0

    override fun encrypt(plain: ByteArray): EncryptedBlob {
        val text = plain.decodeToString()
        encrypted += text
        return EncryptedBlob(iv = byteArrayOf(next++.toByte()), cipherText = text.reversed().encodeToByteArray())
    }

    override fun decrypt(blob: EncryptedBlob): ByteArray {
        if (!working) throw DecryptionFailedException()
        return blob.cipherText
            .decodeToString()
            .reversed()
            .encodeToByteArray()
    }

    override fun deleteKey() {
        working = false
    }
}

class EncryptedAiKeyStoreTest {
    private val crypto = RecordingCrypto()
    private val state = MutableStateFlow(emptyPreferences())
    private val store =
        object : DataStore<Preferences> {
            override val data: Flow<Preferences> = state

            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
                val next = transform(state.value)
                state.value = next
                return next
            }
        }
    private val keys = EncryptedAiKeyStore(store, crypto)

    @Test
    fun `given a saved key then it is read back and only its last four are previewed`() =
        runTest {
            keys.save(AiProviderId.GEMINI, "AIza-super-secret-1234")

            assertEquals("AIza-super-secret-1234", keys.key(AiProviderId.GEMINI))
            assertEquals("1234", keys.saved.first()[AiProviderId.GEMINI]?.lastFour)
        }

    @Test
    fun `given a saved key then the DataStore never holds it in clear`() =
        runTest {
            keys.save(AiProviderId.OPENAI, "sk-not-in-the-store-9876")

            val stored =
                state.value
                    .asMap()
                    .values
                    .filterIsInstance<String>()
                    .joinToString("|")
            assertFalse(stored.contains("sk-not-in-the-store-9876"), stored)
            assertTrue(crypto.encrypted.contains("sk-not-in-the-store-9876"))
        }

    @Test
    fun `given a saved key then deleting it makes the provider unavailable`() =
        runTest {
            keys.save(AiProviderId.OPENAI, "sk-value-5555")
            keys.delete(AiProviderId.OPENAI)

            assertNull(keys.key(AiProviderId.OPENAI))
            assertNull(keys.saved.first()[AiProviderId.OPENAI])
        }

    @Test
    fun `given a blank key then it deletes instead of storing emptiness`() =
        runTest {
            keys.save(AiProviderId.OPENROUTER, "key-0001")
            keys.save(AiProviderId.OPENROUTER, "   ")

            assertNull(keys.key(AiProviderId.OPENROUTER))
        }

    @Test
    fun `given a short key then no part of it is previewed`() =
        runTest {
            keys.save(AiProviderId.GEMINI, "abc")

            assertNull(keys.saved.first()[AiProviderId.GEMINI]?.lastFour)
        }

    @Test
    fun `given a wipe then every key is gone`() =
        runTest {
            keys.save(AiProviderId.GEMINI, "gemini-key-1111")
            keys.save(AiProviderId.OPENAI, "openai-key-2222")
            keys.deleteAll()

            AiProviderId.entries.forEach { assertNull(keys.key(it)) }
            assertNull(keys.saved.first()[AiProviderId.GEMINI])
        }

    /** A key the Keystore can no longer decrypt reads as absent: the provider becomes unavailable, never a crash. */
    @Test
    fun `given a key the Keystore lost then the provider is unavailable and the save is cleared`() =
        runTest {
            keys.save(AiProviderId.GEMINI, "gemini-key-3333")
            crypto.deleteKey()

            assertNull(keys.key(AiProviderId.GEMINI))
            // The ciphertext is gone; only the class name of the failure is kept, never any part of a key.
            val storedKeys =
                state.value
                    .asMap()
                    .keys
                    .map { it.name }
            assertTrue(
                storedKeys.none { it.startsWith(SettingsKeys.AI_KEY) && it != SettingsKeys.AI_KEY_LOST },
                storedKeys.toString(),
            )
        }

    /** The wipe clears the settings DataStore, so a stored AI key cannot survive it (P19-20). */
    @Test
    fun `given the settings wipe then the encrypted keys are gone`() =
        runTest {
            keys.save(AiProviderId.GEMINI, "gemini-key-4444")
            // The wipe clears every preference; the key store reads whatever is left, so this is the same path.
            store.updateData { emptyPreferences() }

            assertNull(keys.key(AiProviderId.GEMINI))
            assertNull(keys.saved.first()[AiProviderId.GEMINI])
        }

    @Test
    fun `given the on-device provider then it never has a key`() =
        runTest {
            keys.save(AiProviderId.ON_DEVICE, "whatever")

            assertNull(keys.key(AiProviderId.ON_DEVICE))
            assertTrue(state.value.asMap().isEmpty())
        }

    @Test
    fun `given a blank key for a provider that never had one then nothing is written`() =
        runTest {
            keys.save(AiProviderId.GEMINI, "   ")

            assertTrue(state.value.asMap().isEmpty())
        }

    @Test
    fun `given a key shorter than the preview threshold then only the presence is shown`() =
        runTest {
            keys.save(AiProviderId.GEMINI, "short")

            assertEquals(AiKeyPreview(null), keys.saved.first()[AiProviderId.GEMINI])
        }

    @Test
    fun `given a stored value that is not a blob then the provider reads as unavailable`() =
        runTest {
            store.updateData { it.toMutablePreferences().apply { this[KEY] = "garbage" } }

            assertNull(keys.key(AiProviderId.GEMINI))
        }

    private companion object {
        val KEY =
            androidx.datastore.preferences.core
                .stringPreferencesKey(SettingsKeys.aiKey("gemini"))
    }
}
