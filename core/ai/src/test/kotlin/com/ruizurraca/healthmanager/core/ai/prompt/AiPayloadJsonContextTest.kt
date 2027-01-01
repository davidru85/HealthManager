package com.ruizurraca.healthmanager.core.ai.prompt

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.model.ai.AiActiveStats
import com.ruizurraca.healthmanager.core.model.ai.AiDashboardStat
import com.ruizurraca.healthmanager.core.model.ai.AiDayValue
import com.ruizurraca.healthmanager.core.model.ai.AiDelta
import com.ruizurraca.healthmanager.core.model.ai.AiExerciseStats
import com.ruizurraca.healthmanager.core.model.ai.AiHourlyKcal
import com.ruizurraca.healthmanager.core.model.ai.AiPayload
import com.ruizurraca.healthmanager.core.model.ai.AiPeriod
import com.ruizurraca.healthmanager.core.model.ai.AiRestingStats
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import com.ruizurraca.healthmanager.core.model.ai.AiSleep
import com.ruizurraca.healthmanager.core.model.ai.AiSleepStats
import com.ruizurraca.healthmanager.core.model.ai.AiStats
import com.ruizurraca.healthmanager.core.model.ai.AiTypeMinutes
import com.ruizurraca.healthmanager.core.model.ai.AiUsual
import com.ruizurraca.healthmanager.core.model.ai.AiWeightChange
import com.ruizurraca.healthmanager.core.model.ai.AiWeightStats
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** The keys of `docs/tasks/P19.md` §13 and no others. */
class AiPayloadJsonContextTest {
    private val day = LocalDate.of(2026, 12, 31)
    private val time = LocalTime.of(23, 0)
    private val value = AiDayValue(day, 1.0)
    private val delta = AiDelta(-1.0, day)

    private val base = AiPayload(AiScope.Dashboard, AiPeriod(day, day))

    private fun paths(
        element: JsonElement,
        prefix: String = "",
    ): Set<String> =
        when (element) {
            is JsonObject ->
                element.entries.flatMap { (key, child) -> setOf("$prefix$key") + paths(child, "$prefix$key.") }.toSet()
            is JsonArray -> element.flatMap { paths(it, prefix) }.toSet()
            else -> emptySet()
        }

    private fun added(payload: AiPayload) = paths(AiPayloadJson.of(payload, "X")) - paths(AiPayloadJson.of(base, "X"))

    private fun keys(
        prefix: String,
        vararg names: String,
    ) = setOf(prefix) + names.map { "$prefix.$it" }

    @Test
    fun `given a sleep detail then its keys are those named`() {
        val sleep = AiSleep(day, time, time, 1, 1, emptyMap(), 0, true, 90, mapOf(SleepStageGroup.DEEP to 20), 2)
        val usual = AiUsual.Night(1, time, time, mapOf(SleepStageGroup.DEEP to 20), 50)

        assertThat(added(base.copy(sleep = listOf(sleep), asOf = time, usual = usual))).isEqualTo(
            keys(
                "sleep",
                "wakeDate",
                "bedTime",
                "wakeTime",
                "inBedMinutes",
                "asleepMinutes",
                "napMinutes",
                "isNap",
                "asleepPct",
                "stagePct",
                "stagePct.DEEP",
                "awakeBlocks",
            ) +
                keys(
                    "usual",
                    "averageAsleepMinutes",
                    "bedTime",
                    "wakeTime",
                    "stagePct",
                    "stagePct.DEEP",
                    "restingBpm",
                ) +
                setOf("asOf", "dayInProgress"),
        )
    }

    @Test
    fun `given the other usual blocks then their keys are those named`() {
        assertThat(added(base.copy(usual = AiUsual.Steps(1, 1, 1, 1, 9)))).isEqualTo(
            keys("usual", "averageTotal", "lowestTotal", "highestTotal", "averageByAsOf", "peakHour"),
        )
        assertThat(added(base.copy(usual = AiUsual.Exercise(3, 1, 1, 90, 120)))).isEqualTo(
            keys("usual", "sessions", "averageMinutes", "longestMinutes", "averageBpm", "maxBpm"),
        )
        assertThat(added(base.copy(usual = AiUsual.HeartRate(1, 1, 1, 1)))).isEqualTo(
            keys("usual", "minBpm", "avgBpm", "maxBpm", "restingBpm"),
        )
    }

    @Test
    fun `given the detail figures then their keys are those named`() {
        val payload =
            base.copy(
                change = AiWeightChange(delta, delta, delta),
                isLatest = false,
                peakHour = 9,
                last7DaysMinutes = 10,
            )

        assertThat(added(payload)).isEqualTo(
            setOf("change", "isLatest", "peakHour", "last7DaysMinutes") +
                listOf("sincePrevious", "since30Days", "sinceOldest").flatMap {
                    keys("change.$it", "value", "date")
                },
        )
    }

    @Test
    fun `given trend statistics then their keys are those named`() {
        val stats =
            AiStats(
                last30 = 1.0,
                previous30 = 1.0,
                highest = value,
                lowest = value,
                weekday = 1.0,
                weekend = 1.0,
                calories = AiActiveStats(1.0, 1.0),
                resting = AiRestingStats(1.0, 1.0),
                sleep = AiSleepStats(time, time, 1, 1),
                weight = AiWeightStats(value, value, 0.0),
                exercise =
                    AiExerciseStats(listOf(AiTypeMinutes("t", 1, 1)), listOf(1, 2, 3, 4), listOf(DayOfWeek.MONDAY), 9),
            )
        val payload = base.copy(stats = stats, typicalDayByHour = listOf(AiHourlyKcal(7, 1.0, 1.0)))

        assertThat(added(payload)).isEqualTo(
            keys(
                "stats",
                "last30",
                "previous30",
                "highest",
                "highest.date",
                "highest.value",
                "lowest",
                "lowest.date",
                "lowest.value",
                "weekday",
                "weekend",
                "activeLast30",
                "activePrevious30",
                "restingLast30",
                "restingPrevious30",
                "bedTime",
                "wakeTime",
                "bedTimeSpreadMinutes",
                "naps",
                "first",
                "first.date",
                "first.value",
                "latest",
                "latest.date",
                "latest.value",
                "change",
                "byType",
                "byType.type",
                "byType.sessions",
                "byType.minutes",
                "weekMinutes",
                "usualWeekdays",
                "usualStartHour",
            ) + keys("typicalDayByHour", "hour", "totalKcal", "activeKcal"),
        )
    }

    @Test
    fun `given dashboard statistics then each metric has its three figures`() {
        val payload = base.copy(dashboardStats = mapOf(HealthDataType.HEART_RATE to AiDashboardStat(1.0, 1.0, 1.0)))

        assertThat(
            added(payload),
        ).isEqualTo(keys("stats", "heartRate") + keys("stats.heartRate", "today", "last7", "previous30"))
    }
}
