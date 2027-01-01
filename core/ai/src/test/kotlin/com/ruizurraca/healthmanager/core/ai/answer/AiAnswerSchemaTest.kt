package com.ruizurraca.healthmanager.core.ai.answer

import assertk.assertThat
import assertk.assertions.containsAtLeast
import assertk.assertions.doesNotContain
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Test

class AiAnswerSchemaTest {
    @Test
    fun `given either schema then the assessment and its lists are required`() {
        listOf(false, true).forEach { strict ->
            val required =
                AiAnswerSchema
                    .of(strict)
                    .getValue("required")
                    .jsonArray
                    .map { it.jsonPrimitive.content }

            assertThat(required).containsAtLeast("headline", "assessment", "wentWell", "toImprove", "findings")
        }
    }

    /** A provider that enforces a length cuts the sentence there (P19-30); the prompt states the limits instead. */
    @Test
    fun `given either schema then no text length is enforced`() {
        listOf(false, true).forEach { strict ->
            assertThat(AiAnswerSchema.of(strict).toString()).doesNotContain("maxLength")
        }
    }
}
