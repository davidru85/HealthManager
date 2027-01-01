package com.ruizurraca.healthmanager.core.ai.prompt

import com.ruizurraca.healthmanager.core.model.ai.AiPayload
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * The JSON of `docs/tasks/P19.md` §3.2, written key by key: only what is named here can leave the phone.
 * Nulls and empty lists are left out, and the scope contributes its name only, never its id.
 */
internal object AiPayloadJson {
    fun of(
        payload: AiPayload,
        scopeName: String,
    ): JsonObject =
        buildJsonObject {
            put("scope", scopeName)
            putJsonObject("period") {
                put("from", payload.period.from.toString())
                put("to", payload.period.to.toString())
            }
            put("unitSystem", payload.unitSystem.name)
            activityRows(payload)
            bodyRows(payload)
            sleepRows(payload)
            exerciseRows(payload)
            context(payload)
        }
}

internal fun <T> JsonObjectBuilder.rows(
    name: String,
    items: List<T>,
    row: JsonObjectBuilder.(T) -> Unit,
) {
    if (items.isNotEmpty()) {
        putJsonArray(name) { items.forEach { item -> addJsonObject { row(item) } } }
    }
}

internal fun JsonObjectBuilder.optional(
    name: String,
    value: Number?,
) {
    if (value != null) put(name, value)
}

internal fun JsonObjectBuilder.optional(
    name: String,
    value: Any?,
) {
    if (value != null) put(name, value.toString())
}

private fun JsonObjectBuilder.activityRows(payload: AiPayload) {
    rows("steps", payload.steps) {
        put("date", it.date.toString())
        put("total", it.total)
    }
    rows("stepsHourly", payload.stepsHourly) {
        put("hour", it.hour)
        put("count", it.count)
    }
    rows("calories", payload.calories) {
        put("date", it.date.toString())
        optional("totalKcal", it.totalKcal)
        optional("activeKcal", it.activeKcal)
    }
}

private fun JsonObjectBuilder.bodyRows(payload: AiPayload) {
    rows("weight", payload.weight) {
        put("date", it.date.toString())
        put("time", it.time.toString())
        put("value", it.value)
    }
    rows("heartRateDaily", payload.heartRateDaily) {
        put("date", it.date.toString())
        optional("minBpm", it.minBpm)
        optional("avgBpm", it.avgBpm)
        optional("maxBpm", it.maxBpm)
        optional("restingBpm", it.restingBpm)
    }
    rows("heartRateHourly", payload.heartRateHourly) {
        put("hour", it.hour)
        put("minBpm", it.minBpm)
        put("avgBpm", it.avgBpm)
        put("maxBpm", it.maxBpm)
    }
}

private fun JsonObjectBuilder.sleepRows(payload: AiPayload) {
    rows("sleep", payload.sleep) {
        put("wakeDate", it.wakeDate.toString())
        optional("bedTime", it.bedTime)
        optional("wakeTime", it.wakeTime)
        optional("inBedMinutes", it.inBedMinutes)
        optional("asleepMinutes", it.asleepMinutes)
        if (it.stageMinutes.isNotEmpty()) {
            putJsonObject("stageMinutes") {
                it.stageMinutes.forEach { (group, minutes) -> put(group.name, minutes) }
            }
        }
        put("napMinutes", it.napMinutes)
        if (it.isNap) put("isNap", true)
        optional("asleepPct", it.asleepPct)
        shares("stagePct", it.stagePct)
        optional("awakeBlocks", it.awakeBlocks)
    }
    rows("stages", payload.stages) {
        put("group", it.group.name)
        put("start", it.start.toString())
        put("minutes", it.minutes)
    }
}

private fun JsonObjectBuilder.exerciseRows(payload: AiPayload) {
    rows("exercise", payload.exercise) {
        put("date", it.date.toString())
        put("start", it.start.toString())
        put("type", it.type)
        put("minutes", it.minutes)
    }
    payload.heartRateWindow?.let { window ->
        putJsonObject("heartRateWindow") {
            put("minBpm", window.minBpm)
            put("avgBpm", window.avgBpm)
            put("maxBpm", window.maxBpm)
            put("minAt", window.minAt.toString())
            put("maxAt", window.maxAt.toString())
            rows("segments", window.segments) {
                put("start", it.start.toString())
                put("minBpm", it.minBpm)
                put("avgBpm", it.avgBpm)
                put("maxBpm", it.maxBpm)
            }
        }
    }
    rows("weeks", payload.weeks) {
        put("weekStart", it.weekStart.toString())
        put("daysWithData", it.daysWithData)
        put("average", it.average)
    }
}
