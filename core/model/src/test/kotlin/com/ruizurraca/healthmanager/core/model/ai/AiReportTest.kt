package com.ruizurraca.healthmanager.core.model.ai

import org.junit.Test
import kotlin.test.assertFailsWith

class AiReportTest {
    private fun content(
        headline: String,
        assessment: String,
    ) = AiReportContent(headline, assessment, emptyList(), emptyList(), emptyList(), null, null)

    @Test
    fun `given a blank headline then the content is rejected`() {
        assertFailsWith<IllegalArgumentException> { content("  ", "a") }
    }

    @Test
    fun `given a blank assessment then the content is rejected`() {
        assertFailsWith<IllegalArgumentException> { content("h", " ") }
    }
}
