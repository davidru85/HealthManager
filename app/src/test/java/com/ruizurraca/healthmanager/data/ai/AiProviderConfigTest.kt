package com.ruizurraca.healthmanager.data.ai

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiProviderConfigTest {

    @Test
    fun isConfiguredTrueWhenAllFieldsPresent() {
        val config = AiProviderConfig(baseUrl = "https://api.example.com", model = "model-x", apiKey = "key")
        assertTrue(config.isConfigured)
    }

    @Test
    fun isConfiguredFalseWhenAnyFieldBlank() {
        assertFalse(AiProviderConfig("", "model-x", "key").isConfigured)
        assertFalse(AiProviderConfig("https://api.example.com", "", "key").isConfigured)
        assertFalse(AiProviderConfig("https://api.example.com", "model-x", "").isConfigured)
    }
}
