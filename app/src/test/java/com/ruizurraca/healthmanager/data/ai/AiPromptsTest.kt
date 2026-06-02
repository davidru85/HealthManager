package com.ruizurraca.healthmanager.data.ai

import org.junit.Assert.assertTrue
import org.junit.Test

class AiPromptsTest {

    @Test
    fun healthAnalysisIncludesInstructionsAndEmbedsPayload() {
        val prompt = AiPrompts.healthAnalysis("{\"k\":\"v\"}")

        assertTrue(prompt.contains("Spanish"))
        assertTrue(prompt.contains("Markdown"))
        assertTrue(prompt.contains("not medical advice"))
        assertTrue(prompt.contains("{\"k\":\"v\"}"))
    }
}
