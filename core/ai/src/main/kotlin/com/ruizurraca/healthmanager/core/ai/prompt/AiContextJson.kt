package com.ruizurraca.healthmanager.core.ai.prompt

import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.model.ai.AiDayValue
import com.ruizurraca.healthmanager.core.model.ai.AiDelta
import com.ruizurraca.healthmanager.core.model.ai.AiPayload
import com.ruizurraca.healthmanager.core.model.ai.AiStats
import com.ruizurraca.healthmanager.core.model.ai.AiUsual
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/** The app-computed figures of `docs/tasks/P19.md` §13, key by key like the rest of the payload. */
internal fun JsonObjectBuilder.context(payload: AiPayload) {
    payload.asOf?.let {
        put("asOf", it.toString())
        put("dayInProgress", true)
    }
    payload.usual?.let { usual(it) }
    payload.stats?.let { stats(it) }
    dashboard(payload)
    rows("typicalDayByHour", payload.typicalDayByHour) {
        put("hour", it.hour)
        optional("totalKcal", it.totalKcal)
        optional("activeKcal", it.activeKcal)
    }
    payload.change?.let {
        putJsonObject("change") {
            delta("sincePrevious", it.sincePrevious)
            delta("since30Days", it.since30Days)
            delta("sinceOldest", it.sinceOldest)
        }
    }
    payload.isLatest?.let { put("isLatest", it) }
    optional("peakHour", payload.peakHour)
    optional("last7DaysMinutes", payload.last7DaysMinutes)
}

internal fun JsonObjectBuilder.shares(
    name: String,
    shares: Map<SleepStageGroup, Int>,
) {
    if (shares.isNotEmpty()) {
        putJsonObject(name) { shares.forEach { (group, percent) -> put(group.name, percent) } }
    }
}

private fun JsonObjectBuilder.usual(usual: AiUsual) =
    putJsonObject("usual") {
        when (usual) {
            is AiUsual.Steps -> {
                put("averageTotal", usual.averageTotal)
                put("lowestTotal", usual.lowestTotal)
                put("highestTotal", usual.highestTotal)
                optional("averageByAsOf", usual.averageByAsOf)
                optional("peakHour", usual.peakHour)
            }
            is AiUsual.Night -> {
                put("averageAsleepMinutes", usual.averageAsleepMinutes)
                put("bedTime", usual.bedTime.toString())
                put("wakeTime", usual.wakeTime.toString())
                shares("stagePct", usual.stagePct)
                optional("restingBpm", usual.restingBpm)
            }
            is AiUsual.Exercise -> {
                put("sessions", usual.sessions)
                put("averageMinutes", usual.averageMinutes)
                put("longestMinutes", usual.longestMinutes)
                optional("averageBpm", usual.averageBpm)
                optional("maxBpm", usual.maxBpm)
            }
            is AiUsual.HeartRate -> {
                optional("minBpm", usual.minBpm)
                optional("avgBpm", usual.avgBpm)
                optional("maxBpm", usual.maxBpm)
                optional("restingBpm", usual.restingBpm)
            }
        }
    }

private fun JsonObjectBuilder.stats(stats: AiStats) =
    putJsonObject("stats") {
        optional("last30", stats.last30)
        optional("previous30", stats.previous30)
        dayValue("highest", stats.highest)
        dayValue("lowest", stats.lowest)
        optional("weekday", stats.weekday)
        optional("weekend", stats.weekend)
        stats.calories?.let {
            optional("activeLast30", it.activeLast30)
            optional("activePrevious30", it.activePrevious30)
        }
        stats.resting?.let {
            optional("restingLast30", it.restingLast30)
            optional("restingPrevious30", it.restingPrevious30)
        }
        stats.sleep?.let {
            put("bedTime", it.bedTime.toString())
            put("wakeTime", it.wakeTime.toString())
            put("bedTimeSpreadMinutes", it.bedTimeSpreadMinutes)
            put("naps", it.naps)
        }
        stats.weight?.let {
            dayValue("first", it.first)
            dayValue("latest", it.latest)
            put("change", it.change)
        }
        stats.exercise?.let { exercise ->
            rows("byType", exercise.byType) {
                put("type", it.type)
                put("sessions", it.sessions)
                put("minutes", it.minutes)
            }
            putJsonArray("weekMinutes") { exercise.weekMinutes.forEach { add(JsonPrimitive(it)) } }
            putJsonArray("usualWeekdays") { exercise.usualWeekdays.forEach { add(JsonPrimitive(it.name)) } }
            optional("usualStartHour", exercise.usualStartHour)
        }
    }

private fun JsonObjectBuilder.dashboard(payload: AiPayload) {
    if (payload.dashboardStats.isEmpty()) return
    putJsonObject("stats") {
        payload.dashboardStats.forEach { (type, stat) ->
            putJsonObject(key(type)) {
                optional("today", stat.today)
                optional("last7", stat.last7)
                optional("previous30", stat.previous30)
            }
        }
    }
}

private fun key(type: HealthDataType) =
    when (type) {
        HealthDataType.STEPS -> "steps"
        HealthDataType.CALORIES -> "calories"
        HealthDataType.WEIGHT -> "weight"
        HealthDataType.HEART_RATE -> "heartRate"
        HealthDataType.SLEEP -> "sleep"
        HealthDataType.EXERCISE -> "exercise"
    }

private fun JsonObjectBuilder.dayValue(
    name: String,
    value: AiDayValue?,
) {
    if (value != null) {
        putJsonObject(name) {
            put("date", value.date.toString())
            put("value", value.value)
        }
    }
}

private fun JsonObjectBuilder.delta(
    name: String,
    delta: AiDelta?,
) {
    if (delta != null) {
        putJsonObject(name) {
            put("value", delta.value)
            put("date", delta.date.toString())
        }
    }
}
