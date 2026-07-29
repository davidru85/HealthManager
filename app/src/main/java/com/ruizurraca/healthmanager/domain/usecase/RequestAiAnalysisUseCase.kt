package com.ruizurraca.healthmanager.domain.usecase

import com.ruizurraca.healthmanager.domain.model.AiActivityRecord
import com.ruizurraca.healthmanager.domain.model.AiAnalysisRequest
import com.ruizurraca.healthmanager.domain.model.AiAnalysisResponse
import com.ruizurraca.healthmanager.domain.model.AiCalorieRecord
import com.ruizurraca.healthmanager.domain.model.AiHeartRateSegment
import com.ruizurraca.healthmanager.domain.model.AiHeartRateSummaryRecord
import com.ruizurraca.healthmanager.domain.model.AiHeartRateWindow
import com.ruizurraca.healthmanager.domain.model.AiMetrics
import com.ruizurraca.healthmanager.domain.model.AiSleepRecord
import com.ruizurraca.healthmanager.domain.model.AiStepRecord
import com.ruizurraca.healthmanager.domain.model.AiSyncRange
import com.ruizurraca.healthmanager.domain.model.AiWeightRecord
import com.ruizurraca.healthmanager.domain.model.AiHourlySteps
import com.ruizurraca.healthmanager.domain.model.AiHourlyHeartRate
import com.ruizurraca.healthmanager.domain.model.AiSleepStage
import com.ruizurraca.healthmanager.domain.analytics.StepsAnalytics
import com.ruizurraca.healthmanager.domain.analytics.HeartRateAnalytics
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.repository.AiAnalysisProvider
import com.ruizurraca.healthmanager.domain.repository.AiChoice
import com.ruizurraca.healthmanager.domain.repository.HealthRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import javax.inject.Inject

class RequestAiAnalysisUseCase @Inject constructor(
    private val healthRepository: HealthRepository,
    private val aiAnalysisProvider: AiAnalysisProvider
) {
    suspend fun execute(
        userId: String,
        category: String? = null,
        activityId: String? = null,
        date: String? = null,
        sessionId: String? = null,
        aiChoice: AiChoice? = null
    ): Result<AiAnalysisResponse> {
        return runCatching {
            var start = Instant.EPOCH
            var end = Instant.now()
            val zone = ZoneId.systemDefault()

            if (sessionId != null) {
                // Find session to determine exact start/end
                val session = healthRepository.getSleepRecords(Instant.EPOCH, Instant.now())
                    .firstOrNull { it.id == sessionId }
                if (session != null) {
                    start = session.startTime
                    end = session.endTime
                }
            } else if (date != null) {
                val localDate = LocalDate.parse(date)
                start = localDate.atStartOfDay(zone).toInstant()
                end = localDate.plusDays(1).atStartOfDay(zone).toInstant()
            } else if (category == null) {
                // Dashboard: Last 3 months
                val now = Instant.now()
                start = now.minus(90, ChronoUnit.DAYS)
                end = now
            }

            val metrics = buildMetrics(category, start, end, activityId, sessionId, date)
            val deviceLanguage = java.util.Locale.getDefault().getDisplayName(java.util.Locale.US)
            val request = AiAnalysisRequest(
                userId = userId,
                syncRange = AiSyncRange(
                    startIso = start.toString(),
                    endIso = end.toString()
                ),
                metrics = metrics,
                category = category,
                activityId = activityId,
                date = date,
                sessionId = sessionId,
                language = deviceLanguage
            )

            aiAnalysisProvider.analyzeHealthData(request, aiChoice)
        }
    }

    private suspend fun buildMetrics(
        category: String?,
        start: Instant,
        end: Instant,
        activityId: String? = null,
        sessionId: String? = null,
        date: String? = null
    ): AiMetrics {
        val steps = if (category == null || category.lowercase() == "steps") {
            val rawRecords = healthRepository.getStepsRecords(start, end)
            if (date != null) {
                val localDate = LocalDate.parse(date)
                val hourlyArray = StepsAnalytics.hourlyBuckets(rawRecords, localDate, ZoneId.systemDefault())
                val hourlyList = hourlyArray.mapIndexed { index, stepsCount ->
                    AiHourlySteps(hour = index, count = stepsCount)
                }
                listOf(
                    AiStepRecord(
                        date = date,
                        totalCount = hourlyArray.sum(),
                        hourly = hourlyList
                    )
                )
            } else {
                rawRecords
                    .groupBy { getLocalDateString(it.startTime) }
                    .map { (dateStr, records) ->
                        AiStepRecord(dateStr, records.sumOf { it.count })
                    }
            }
        } else emptyList()

        val weight = if (category == null || category.lowercase() == "weight") {
            healthRepository.getWeightRecords(start, end)
                .map {
                    AiWeightRecord(it.time.toString(), it.weightKg)
                }
        } else emptyList()

        val heartRateSummary = if (category == null || category.lowercase() == "heart_rate") {
            val rawRecords = healthRepository.getHeartRateRecords(start, end)
            if (date != null) {
                val localDate = LocalDate.parse(date)
                val hourlyList = HeartRateAnalytics.hourlyBuckets(rawRecords, localDate, ZoneId.systemDefault())
                    .map { hhr ->
                        AiHourlyHeartRate(
                            hour = hhr.hour,
                            avgBpm = hhr.avgBpm,
                            minBpm = hhr.minBpm,
                            maxBpm = hhr.maxBpm,
                            count = hhr.count
                        )
                    }
                val summary = HeartRateAnalytics.daySummary(rawRecords, localDate, ZoneId.systemDefault())
                if (summary != null) {
                    listOf(
                        AiHeartRateSummaryRecord(
                            date = date,
                            avgBpm = summary.avgBpm,
                            maxBpm = summary.maxBpm,
                            minBpm = summary.minBpm,
                            hourly = hourlyList
                        )
                    )
                } else emptyList()
            } else {
                rawRecords
                    .groupBy { getLocalDateString(it.startTime) }
                    .map { (dateStr, records) ->
                        val avg = records.map { it.avgBpm }.average().toInt().coerceAtLeast(1)
                        val max = records.maxOfOrNull { it.maxBpm } ?: 0
                        val min = records.minOfOrNull { it.minBpm } ?: 0
                        AiHeartRateSummaryRecord(dateStr, avg, max, min)
                    }
            }
        } else emptyList()

        val sleep = if (category == null || category.lowercase() == "sleep") {
            healthRepository.getSleepRecords(start, end)
                .filter { sessionId == null || it.id == sessionId }
                .map { session ->
                    AiSleepRecord(
                        date = getLocalDateString(session.startTime),
                        durationMinutes = session.durationMinutes,
                        stages = if (sessionId != null || date != null) {
                            session.stages.map { stage ->
                                AiSleepStage(
                                    type = stage.type.name,
                                    startTimeIso = stage.startTime.toString(),
                                    endTimeIso = stage.endTime.toString(),
                                    durationMinutes = stage.durationMinutes
                                )
                            }
                        } else emptyList(),
                        // Only for a single session: fetching the overnight trace of every
                        // night in a full history would be far too expensive.
                        heartRate = if (sessionId != null) {
                            heartRateWindow(session.startTime, session.endTime)
                        } else null
                    )
                }
        } else emptyList()

        val calories = if (category == null || category.lowercase() == "calories") {
            healthRepository.getCaloriesRecords(start, end)
                .groupBy { getLocalDateString(it.startTime) }
                .map { (dateStr, records) ->
                    val active = records.filter { it.type == HealthRecord.Calories.CalorieType.ACTIVE }.sumOf { it.calories }.toInt()
                    val basal = records.filter { it.type == HealthRecord.Calories.CalorieType.BASAL }.sumOf { it.calories }.toInt()
                    AiCalorieRecord(dateStr, active, basal)
                }
        } else emptyList()

        val activities = if (category == null || category.lowercase() == "activity") {
            healthRepository.getExerciseRecords(start, end)
                .filter { activityId == null || it.id == activityId }
                .map {
                    val duration = ChronoUnit.MINUTES.between(it.startTime, it.endTime)
                    AiActivityRecord(
                        date = getLocalDateString(it.startTime),
                        type = it.exerciseType,
                        durationMinutes = duration,
                        title = it.title,
                        notes = it.notes,
                        // Only for a single activity, for the same cost reason as sleep above.
                        heartRate = if (activityId != null) {
                            heartRateWindow(it.startTime, it.endTime)
                        } else null
                    )
                }
        } else emptyList()

        return AiMetrics(
            steps = steps,
            weight = weight,
            heartRateSummary = heartRateSummary,
            sleep = sleep,
            calories = calories,
            activities = activities
        )
    }

    /**
     * Heart-rate readings recorded between [start] and [end], shaped for the prompt
     * payload. Null when the window holds no readings, so the model can tell the
     * difference between "no data" and a flat trace.
     */
    private suspend fun heartRateWindow(start: Instant, end: Instant): AiHeartRateWindow? {
        val records = healthRepository.getHeartRateRecords(start, end)
        val summary = HeartRateAnalytics.windowSummary(records, start, end) ?: return null
        return AiHeartRateWindow(
            startIso = summary.start.toString(),
            endIso = summary.end.toString(),
            avgBpm = summary.avgBpm,
            minBpm = summary.minBpm,
            maxBpm = summary.maxBpm,
            minBpmTimeIso = summary.minBpmTime.toString(),
            maxBpmTimeIso = summary.maxBpmTime.toString(),
            sampleCount = summary.sampleCount,
            segments = summary.segments.map { segment ->
                AiHeartRateSegment(
                    startIso = segment.startTime.toString(),
                    endIso = segment.endTime.toString(),
                    avgBpm = segment.avgBpm,
                    minBpm = segment.minBpm,
                    maxBpm = segment.maxBpm,
                    count = segment.count
                )
            }
        )
    }

    private fun getLocalDateString(instant: Instant): String {
        return instant.atZone(ZoneOffset.UTC).toLocalDate().toString()
    }
}
