package com.ruizurraca.healthmanager.core.ai.answer

import com.ruizurraca.healthmanager.core.model.ai.AiTopic
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

private const val HEADLINE = 80
private const val SUMMARY = 320
private const val FINDING_TITLE = 40
private const val FINDING_TEXT = 220
private const val ACTION_TITLE = 50
private const val ACTION_DETAIL = 160

private val REQUIRED = listOf("headline", "summary", "findings", "actions")
private val OPTIONAL = listOf("reference", "missing")

/** The JSON Schema of `output.txt`, for the providers that can be held to one (V-23). */
internal object AiAnswerSchema {
    /** [strict] is OpenAI's rule: every property required, an optional one as a union with null. */
    fun of(strict: Boolean): JsonObject =
        objectSchema(if (strict) REQUIRED + OPTIONAL else REQUIRED) {
            putJsonObject("headline") { string(HEADLINE) }
            putJsonObject("summary") { string(SUMMARY) }
            putJsonObject("findings") { array(min = 1, max = MAX_FINDINGS) { finding() } }
            putJsonObject("actions") { array(min = 0, max = MAX_ACTIONS) { action() } }
            OPTIONAL.forEach { name ->
                putJsonObject(name) {
                    if (strict) {
                        putJsonArray("type") {
                            add("string")
                            add("null")
                        }
                    } else {
                        put("type", "string")
                    }
                }
            }
        }

    private fun finding() =
        objectSchema(listOf("topic", "title", "text", "versusUsual", "tone")) {
            putJsonObject("topic") { choice(AiTopic.entries.map { it.name.lowercase() }) }
            putJsonObject("title") { string(FINDING_TITLE) }
            putJsonObject("text") { string(FINDING_TEXT) }
            putJsonObject("versusUsual") { choice(listOf("higher", "same", "lower", "unknown")) }
            putJsonObject("tone") { choice(listOf("positive", "neutral", "improve")) }
        }

    private fun action() =
        objectSchema(listOf("title", "detail")) {
            putJsonObject("title") { string(ACTION_TITLE) }
            putJsonObject("detail") { string(ACTION_DETAIL) }
        }

    private fun objectSchema(
        required: List<String>,
        properties: JsonObjectBuilder.() -> Unit,
    ) = buildJsonObject {
        put("type", "object")
        putJsonObject("properties", properties)
        putJsonArray("required") { required.forEach { add(it) } }
        put("additionalProperties", false)
    }

    private fun JsonObjectBuilder.string(maxLength: Int) {
        put("type", "string")
        put("maxLength", maxLength)
    }

    private fun JsonObjectBuilder.choice(values: List<String>) {
        put("type", "string")
        putJsonArray("enum") { values.forEach { add(it) } }
    }

    private fun JsonObjectBuilder.array(
        min: Int,
        max: Int,
        items: () -> JsonObject,
    ) {
        put("type", "array")
        put("items", items())
        put("minItems", min)
        put("maxItems", max)
    }
}
