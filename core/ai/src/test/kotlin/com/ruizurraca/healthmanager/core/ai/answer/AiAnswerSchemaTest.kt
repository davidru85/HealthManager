package com.ruizurraca.healthmanager.core.ai.answer

import assertk.assertThat
import assertk.assertions.containsAtLeast
import assertk.assertions.doesNotContain
import assertk.assertions.isEqualTo
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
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

    /** A required brief text of its own: the screen never cuts the detailed assessment to get it (ADR-045). */
    @Test
    fun `given either schema then the summary is required and the detailed keys are unchanged`() {
        listOf(false, true).forEach { strict ->
            val properties = AiAnswerSchema.of(strict).getValue("properties").jsonObject

            assertThat(properties.keys)
                .containsAtLeast("headline", "summary", "assessment", "wentWell", "toImprove", "findings")
            assertThat(
                properties
                    .getValue("summary")
                    .jsonObject
                    .getValue("type")
                    .jsonPrimitive.content,
            ).isEqualTo("string")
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
