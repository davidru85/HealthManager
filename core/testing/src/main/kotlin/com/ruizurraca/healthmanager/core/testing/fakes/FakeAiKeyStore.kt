package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.ai.AiKeyPreview
import com.ruizurraca.healthmanager.core.domain.ai.AiKeyStore
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Keeps the plaintext of everything saved, which the real store never does, so a test can assert what reached
 * it. [saved] carries only the preview the real store would show.
 */
class FakeAiKeyStore : AiKeyStore {
    val plaintext = MutableStateFlow<Map<AiProviderId, String>>(emptyMap())

    override val saved = MutableStateFlow<Map<AiProviderId, AiKeyPreview>>(emptyMap())

    /** What was saved, by provider, for the assertions of a test. */
    val savedText = plaintext

    override suspend fun save(
        provider: AiProviderId,
        key: String,
    ) {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) {
            delete(provider)
            return
        }
        plaintext.value = plaintext.value + (provider to trimmed)
        val preview = AiKeyPreview(if (trimmed.length >= MIN_FOR_PREVIEW) trimmed.takeLast(FOUR) else null)
        saved.value = saved.value + (provider to preview)
    }

    override suspend fun delete(provider: AiProviderId) {
        plaintext.value = plaintext.value - provider
        saved.value = saved.value - provider
    }

    override suspend fun deleteAll() {
        plaintext.value = emptyMap()
        saved.value = emptyMap()
    }

    /** Seeds a key the way a previous session would have left it. */
    fun store(
        provider: AiProviderId,
        key: String,
    ) {
        plaintext.value = plaintext.value + (provider to key)
        saved.value = saved.value + (provider to AiKeyPreview(key.takeLast(FOUR)))
    }
}

/** The same thresholds the real store uses, so a fake cannot preview more than the app would. */
private const val MIN_FOR_PREVIEW = 12
private const val FOUR = 4
