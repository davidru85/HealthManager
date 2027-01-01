package com.ruizurraca.healthmanager.core.model.ai

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

data class AiDayValue(
    val date: LocalDate,
    val value: Double,
)

/** Figures of a trend, calculated by the app so the model does no arithmetic. Each block may be absent. */
data class AiStats(
    val last30: Double? = null,
    val previous30: Double? = null,
    val highest: AiDayValue? = null,
    val lowest: AiDayValue? = null,
    val weekday: Double? = null,
    val weekend: Double? = null,
    val calories: AiActiveStats? = null,
    val resting: AiRestingStats? = null,
    val sleep: AiSleepStats? = null,
    val weight: AiWeightStats? = null,
    val exercise: AiExerciseStats? = null,
)

data class AiActiveStats(
    val activeLast30: Double?,
    val activePrevious30: Double?,
)

data class AiRestingStats(
    val restingLast30: Double?,
    val restingPrevious30: Double?,
)

data class AiSleepStats(
    val bedTime: LocalTime,
    val wakeTime: LocalTime,
    val bedTimeSpreadMinutes: Long,
    val naps: Int,
)

data class AiWeightStats(
    val first: AiDayValue,
    val latest: AiDayValue,
    val change: Double,
)

data class AiTypeMinutes(
    val type: String,
    val sessions: Int,
    val minutes: Long,
)

data class AiExerciseStats(
    val byType: List<AiTypeMinutes>,
    /** Four blocks of seven days ending today, oldest first. */
    val weekMinutes: List<Long>,
    val usualWeekdays: List<DayOfWeek>,
    val usualStartHour: Int?,
)

/** One metric on the dashboard: today, the last 7 full days and the 30 before them. */
data class AiDashboardStat(
    val today: Double?,
    val last7: Double?,
    val previous30: Double?,
)

data class AiHourlyKcal(
    val hour: Int,
    val totalKcal: Double?,
    val activeKcal: Double?,
)
