package com.ruizurraca.healthmanager.core.model.ai

import org.junit.Test
import java.time.Instant
import kotlin.test.assertFailsWith

class AiReportTest {
    @Test
    fun `given a blank markdown then AiReport is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            AiReport(markdown = "  ", provider = AiProviderId.GEMINI, model = "m", createdAt = Instant.EPOCH)
        }
    }
}
