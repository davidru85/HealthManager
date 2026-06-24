package com.ruizurraca.healthmanager.domain.usecase

import com.ruizurraca.healthmanager.domain.model.AiActivityRecord
import com.ruizurraca.healthmanager.domain.model.AiAnalysisRequest
import com.ruizurraca.healthmanager.domain.model.AiAnalysisResponse
import com.ruizurraca.healthmanager.domain.model.AiCalorieRecord
import com.ruizurraca.healthmanager.domain.model.AiHeartRateSummaryRecord
import com.ruizurraca.healthmanager.domain.model.AiMetrics
import com.ruizurraca.healthmanager.domain.model.AiSleepRecord
import com.ruizurraca.healthmanager.domain.model.AiStepRecord
import com.ruizurraca.healthmanager.domain.model.AiSyncRange
import com.ruizurraca.healthmanager.domain.model.AiWeightRecord
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.repository.AiAnalysisProvider
import com.ruizurraca.healthmanager.domain.repository.AiChoice
import com.ruizurraca.healthmanager.domain.repository.HealthRepository
import java.time.Instant
import java.time.LocalDate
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
        aiChoice: AiChoice? = null
    ): Result<AiAnalysisResponse> {
        return runCatching {
            val now = Instant.now()

            val (start, end) = if (category == null) {
                // Dashboard: Last 3 months
                Pair(now.minus(90, ChronoUnit.DAYS), now)
            } else {
                // Category: All available data
                Pair(Instant.EPOCH, now)
            }

            val metrics = buildMetrics(category, start, end, activityId)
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
                language = deviceLanguage
            )

            aiAnalysisProvider.analyzeHealthData(request, aiChoice)
        }
    }

    private suspend fun buildMetrics(
        category: String?,
        start: Instant,
        end: Instant,
        activityId: String? = null
    ): AiMetrics {
        val steps = if (category == null || category.lowercase() == "steps") {
            healthRepository.getStepsRecords(start, end)
                .groupBy { getLocalDateString(it.startTime) }
                .map { (date, records) ->
                    AiStepRecord(date, records.sumOf { it.count })
                }
        } else emptyList()

        val weight = if (category == null || category.lowercase() == "weight") {
            healthRepository.getWeightRecords(start, end)
                .map {
                    AiWeightRecord(it.time.toString(), it.weightKg)
                }
        } else emptyList()

        val heartRateSummary = if (category == null || category.lowercase() == "heart_rate") {
            healthRepository.getHeartRateRecords(start, end)
                .groupBy { getLocalDateString(it.startTime) }
                .map { (date, records) ->
                    val avg = records.map { it.avgBpm }.average().toInt().coerceAtLeast(1)
                    val max = records.maxOfOrNull { it.maxBpm } ?: 0
                    val min = records.minOfOrNull { it.minBpm } ?: 0
                    AiHeartRateSummaryRecord(date, avg, max, min)
                }
        } else emptyList()

        val sleep = if (category == null || category.lowercase() == "sleep") {
            healthRepository.getSleepRecords(start, end)
                .groupBy { getLocalDateString(it.startTime) }
                .map { (date, records) ->
                    AiSleepRecord(date, records.sumOf { it.durationMinutes })
                }
        } else emptyList()

        val calories = if (category == null || category.lowercase() == "calories") {
            healthRepository.getCaloriesRecords(start, end)
                .groupBy { getLocalDateString(it.startTime) }
                .map { (date, records) ->
                    val active = records.filter { it.type == HealthRecord.Calories.CalorieType.ACTIVE }.sumOf { it.calories }.toInt()
                    val basal = records.filter { it.type == HealthRecord.Calories.CalorieType.BASAL }.sumOf { it.calories }.toInt()
                    AiCalorieRecord(date, active, basal)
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
                        notes = it.notes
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

    private fun getLocalDateString(instant: Instant): String {
        return LocalDate.ofInstant(instant, ZoneOffset.UTC).toString()
    }
}
