package com.ruizurraca.healthmanager.core.ai.answer

import com.ruizurraca.healthmanager.core.model.ai.AiAction
import com.ruizurraca.healthmanager.core.model.ai.AiComparison
import com.ruizurraca.healthmanager.core.model.ai.AiFinding
import com.ruizurraca.healthmanager.core.model.ai.AiReportContent
import com.ruizurraca.healthmanager.core.model.ai.AiTone
import com.ruizurraca.healthmanager.core.model.ai.AiTopic
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal const val MAX_FINDINGS = 4
internal const val MAX_ACTIONS = 3

/** A topic the app never colours as good or bad, whatever the model says (ADR-042). */
private val NEUTRAL_TOPICS = setOf(AiTopic.HEART_RATE, AiTopic.WEIGHT, AiTopic.CALORIES)

/** Reads the JSON report out of a model's answer; null when there is none to read. */
internal object AiAnswerParser {
    fun parse(answer: String): AiReportContent? = firstObject(answer)?.let(::content)

    private fun content(json: JsonObject): AiReportContent? {
        val headline = json.text("headline")
        val findings = json.objects("findings").mapNotNull(::finding).take(MAX_FINDINGS)
        return if (headline == null || findings.isEmpty()) {
            null
        } else {
            AiReportContent(
                headline = headline,
                summary = json.text("summary").orEmpty(),
                findings = findings,
                actions = json.objects("actions").mapNotNull(::action).take(MAX_ACTIONS),
                reference = json.text("reference"),
                missing = json.text("missing"),
            )
        }
    }

    /** The first `{…}` that is JSON, so code fences and talk around it do not matter. */
    private fun firstObject(answer: String): JsonObject? =
        generateSequence(answer.indexOf('{')) { answer.indexOf('{', it + 1) }
            .takeWhile { it >= 0 }
            .firstNotNullOfOrNull { start -> closing(answer, start)?.let { decode(answer.substring(start, it + 1)) } }

    /** Where the brace opened at [start] closes, not counting braces inside strings. */
    private fun closing(
        text: String,
        start: Int,
    ): Int? {
        var depth = 0
        var quoted = false
        var index = start
        while (index < text.length) {
            when (text[index]) {
                '\\' -> if (quoted) index++
                '"' -> quoted = !quoted
                '{' -> if (!quoted) depth++
                '}' -> if (!quoted && --depth == 0) return index
            }
            index++
        }
        return null
    }

    private fun decode(candidate: String): JsonObject? =
        try {
            Json.parseToJsonElement(candidate) as? JsonObject
        } catch (ignored: SerializationException) {
            null
        }

    private fun finding(json: JsonObject): AiFinding? {
        val text = json.text("text") ?: return null
        val topic = json.value<AiTopic>("topic") ?: AiTopic.ROUTINE
        val tone = json.value<AiTone>("tone") ?: AiTone.NEUTRAL
        return AiFinding(
            topic = topic,
            title = json.text("title").orEmpty(),
            text = text,
            versusUsual = json.value<AiComparison>("versusUsual") ?: AiComparison.UNKNOWN,
            tone = if (topic in NEUTRAL_TOPICS) AiTone.NEUTRAL else tone,
        )
    }

    private fun action(json: JsonObject): AiAction? {
        val title = json.text("title") ?: return null
        return AiAction(title, json.text("detail").orEmpty())
    }

    private fun JsonObject.text(name: String): String? =
        (get(name) as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

    private fun JsonObject.objects(name: String): List<JsonObject> =
        (get(name) as? JsonArray)?.filterIsInstance<JsonObject>().orEmpty()

    private inline fun <reified T : Enum<T>> JsonObject.value(name: String): T? {
        val written = text(name)
        return enumValues<T>().firstOrNull { it.name.equals(written, ignoreCase = true) }
    }
}
