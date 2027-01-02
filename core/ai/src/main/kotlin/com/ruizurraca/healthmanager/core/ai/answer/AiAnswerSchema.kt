package com.ruizurraca.healthmanager.core.ai.answer

import com.ruizurraca.healthmanager.core.model.ai.AiTopic
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

private val REQUIRED = listOf("headline", "summary", "assessment", "wentWell", "toImprove", "findings")
private val OPTIONAL = listOf("reference", "missing")

/** The JSON Schema of `output.txt`, for the providers that can be held to one (V-23). */
internal object AiAnswerSchema {
    /** [strict] is OpenAI's rule: every property required, an optional one as a union with null. */
    fun of(strict: Boolean): JsonObject =
        objectSchema(if (strict) REQUIRED + OPTIONAL else REQUIRED) {
            putJsonObject("headline") { string() }
            putJsonObject("summary") { string() }
            putJsonObject("assessment") { string() }
            putJsonObject("wentWell") { array(min = 0, max = MAX_POINTS) { strings("title", "text") } }
            putJsonObject("toImprove") { array(min = 0, max = MAX_POINTS) { strings("title", "text", "advice") } }
            putJsonObject("findings") { array(min = 0, max = MAX_FINDINGS) { finding() } }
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
        objectSchema(listOf("topic", "title", "text", "versusUsual")) {
            putJsonObject("topic") { choice(AiTopic.entries.map { it.name.lowercase() }) }
            putJsonObject("title") { string() }
            putJsonObject("text") { string() }
            putJsonObject("versusUsual") { choice(listOf("higher", "same", "lower", "unknown")) }
        }

    private fun strings(vararg names: String) =
        objectSchema(names.toList()) { names.forEach { putJsonObject(it) { string() } } }

    private fun objectSchema(
        required: List<String>,
        properties: JsonObjectBuilder.() -> Unit,
    ) = buildJsonObject {
        put("type", "object")
        putJsonObject("properties", properties)
        putJsonArray("required") { required.forEach { add(it) } }
        put("additionalProperties", false)
    }

    /** No `maxLength`: a provider that enforces one cuts the sentence there; `output.txt` states the limits. */
    private fun JsonObjectBuilder.string() {
        put("type", "string")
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
