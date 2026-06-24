package com.ruizurraca.healthmanager.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class AiAnalysisRequest(
    val userId: String,
    val syncRange: AiSyncRange,
    val metrics: AiMetrics,
    val category: String? = null,
    val activityId: String? = null,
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
    val totalCount: Long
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
    val minBpm: Int
)

@Serializable
data class AiSleepRecord(
    val date: String,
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
    val notes: String? = null
)

@Serializable
data class AiAnalysisResponse(
    val reportId: String,
    val timestampIso: String,
    val markdownReport: String
)
