package com.ruizurraca.healthmanager.core.ai.answer

import com.ruizurraca.healthmanager.core.model.ai.AiComparison
import com.ruizurraca.healthmanager.core.model.ai.AiFinding
import com.ruizurraca.healthmanager.core.model.ai.AiImprovement
import com.ruizurraca.healthmanager.core.model.ai.AiPoint
import com.ruizurraca.healthmanager.core.model.ai.AiReportContent
import com.ruizurraca.healthmanager.core.model.ai.AiTopic
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

internal const val MAX_FINDINGS = 4
internal const val MAX_POINTS = 3

/** A summary longer than this is not a summary, and cutting it would show half a sentence (ADR-045). */
internal const val MAX_SUMMARY = 200

/** Reads the JSON report out of a model's answer; null when there is none to read. */
internal object AiAnswerParser {
    fun parse(answer: String): AiReportContent? = firstObject(answer)?.let(::content)

    private fun content(json: JsonObject): AiReportContent? {
        val headline = json.text("headline")
        val summary = json.text("summary")?.takeIf { it.length <= MAX_SUMMARY }
        val assessment = json.text("assessment")
        return if (headline == null || summary == null || assessment == null) {
            null
        } else {
            AiReportContent(
                headline = headline,
                summary = summary,
                assessment = assessment,
                wentWell = json.objects("wentWell").mapNotNull(::point).take(MAX_POINTS),
                toImprove = json.objects("toImprove").mapNotNull(::improvement).take(MAX_POINTS),
                findings = json.objects("findings").mapNotNull(::finding).take(MAX_FINDINGS),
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
        return AiFinding(
            topic = json.value<AiTopic>("topic") ?: AiTopic.ROUTINE,
            title = json.text("title").orEmpty(),
            text = text,
            versusUsual = json.value<AiComparison>("versusUsual") ?: AiComparison.UNKNOWN,
        )
    }

    private fun point(json: JsonObject): AiPoint? = json.text("text")?.let { AiPoint(json.text("title").orEmpty(), it) }

    private fun improvement(json: JsonObject): AiImprovement? =
        point(json)?.let { AiImprovement(it.title, it.text, json.text("advice").orEmpty()) }
}

private fun JsonObject.text(name: String): String? =
    (get(name) as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

private fun JsonObject.objects(name: String): List<JsonObject> =
    (get(name) as? JsonArray)?.filterIsInstance<JsonObject>().orEmpty()

private inline fun <reified T : Enum<T>> JsonObject.value(name: String): T? {
    val written = text(name)
    return enumValues<T>().firstOrNull { it.name.equals(written, ignoreCase = true) }
}
