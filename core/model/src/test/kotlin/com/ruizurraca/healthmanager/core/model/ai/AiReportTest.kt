package com.ruizurraca.healthmanager.core.model.ai

import org.junit.Test
import kotlin.test.assertFailsWith

class AiReportTest {
    private val finding = AiFinding(AiTopic.SLEEP, "t", "x", AiComparison.SAME, AiTone.NEUTRAL)

    @Test
    fun `given a blank headline then the content is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            AiReportContent("  ", "", listOf(finding), emptyList(), null, null)
        }
    }

    @Test
    fun `given no finding then the content is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            AiReportContent("h", "", emptyList(), emptyList(), null, null)
        }
    }
}
