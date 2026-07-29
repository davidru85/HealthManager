package com.ruizurraca.healthmanager.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class AiAnalysisRequest(
    val userId: String,
    val syncRange: AiSyncRange,
    val metrics: AiMetrics,
    val category: String? = null,
    val activityId: String? = null,
    val date: String? = null,
    val sessionId: String? = null,
    val language: String? = null
)

@Serializable
data class AiSyncRange(
    val startIso: String,
    val endIso: String
)

@Serializable
data class AiMetrics(
    val steps: List<AiStepRecord> = emptyList(),
    val weight: List<AiWeightRecord> = emptyList(),
    val heartRateSummary: List<AiHeartRateSummaryRecord> = emptyList(),
    val sleep: List<AiSleepRecord> = emptyList(),
    val calories: List<AiCalorieRecord> = emptyList(),
    val activities: List<AiActivityRecord> = emptyList()
)

@Serializable
data class AiStepRecord(
    val date: String,
    val totalCount: Long,
    val hourly: List<AiHourlySteps>? = null
)

@Serializable
data class AiHourlySteps(
    val hour: Int,
    val count: Long
)

@Serializable
data class AiWeightRecord(
    val timeIso: String,
    val weightKg: Double
)

@Serializable
data class AiHeartRateSummaryRecord(
    val date: String,
    val avgBpm: Int,
    val maxBpm: Int,
    val minBpm: Int,
    val hourly: List<AiHourlyHeartRate>? = null
)

@Serializable
data class AiHourlyHeartRate(
    val hour: Int,
    val avgBpm: Int,
    val minBpm: Int,
    val maxBpm: Int,
    val count: Int
)

/**
 * Heart-rate readings taken during one specific session (a night of sleep, a
 * workout), so the report can relate the session to the user's cardiac response.
 * [segments] slices the window chronologically; it is empty when no readings back it.
 */
@Serializable
data class AiHeartRateWindow(
    val startIso: String,
    val endIso: String,
    val avgBpm: Int,
    val minBpm: Int,
    val maxBpm: Int,
    val minBpmTimeIso: String,
    val maxBpmTimeIso: String,
    val sampleCount: Int,
    val segments: List<AiHeartRateSegment> = emptyList()
)

@Serializable
data class AiHeartRateSegment(
    val startIso: String,
    val endIso: String,
    val avgBpm: Int,
    val minBpm: Int,
    val maxBpm: Int,
    val count: Int
)

@Serializable
data class AiSleepRecord(
    val date: String,
    val durationMinutes: Long,
    val stages: List<AiSleepStage> = emptyList(),
    val heartRate: AiHeartRateWindow? = null
)

@Serializable
data class AiSleepStage(
    val type: String,
    val startTimeIso: String,
    val endTimeIso: String,
    val durationMinutes: Long
)

@Serializable
data class AiCalorieRecord(
    val date: String,
    val activeKcal: Int,
    val basalKcal: Int
)

@Serializable
data class AiActivityRecord(
    val date: String,
    val type: String,
    val durationMinutes: Long,
    val title: String? = null,
    val notes: String? = null,
    val heartRate: AiHeartRateWindow? = null
)

@Serializable
data class AiAnalysisResponse(
    val reportId: String,
    val timestampIso: String,
    val markdownReport: String
)
