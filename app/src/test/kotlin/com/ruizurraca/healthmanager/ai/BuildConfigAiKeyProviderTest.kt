package com.ruizurraca.healthmanager.ai

import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BuildConfigAiKeyProviderTest {
    @Test
    fun `given blank keys then key returns null`() {
        val keys = BuildConfigAiKeyProvider(gemini = "", openAi = " ")

        AiProviderId.entries.forEach { assertNull(keys.key(it)) }
    }

    @Test
    fun `given configured keys then each cloud provider gets its own`() {
        val keys = BuildConfigAiKeyProvider(gemini = "g", openAi = "o")

        assertEquals("g", keys.key(AiProviderId.GEMINI))
        assertEquals("o", keys.key(AiProviderId.OPENAI))
        assertNull(keys.key(AiProviderId.OPENROUTER))
        assertNull(keys.key(AiProviderId.ON_DEVICE))
    }
}
