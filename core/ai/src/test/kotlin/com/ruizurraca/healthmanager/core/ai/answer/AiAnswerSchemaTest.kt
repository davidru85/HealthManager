package com.ruizurraca.healthmanager.core.ai.answer

import assertk.assertThat
import assertk.assertions.doesNotContain
import org.junit.Test

class AiAnswerSchemaTest {
    /** A provider that enforces a length cuts the sentence there (P19-30); the prompt states the limits instead. */
    @Test
    fun `given either schema then no text length is enforced`() {
        listOf(false, true).forEach { strict ->
            assertThat(AiAnswerSchema.of(strict).toString()).doesNotContain("maxLength")
        }
    }
}
