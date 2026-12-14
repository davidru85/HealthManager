package com.ruizurraca.healthmanager.core.healthconnect.dto

import com.ruizurraca.healthmanager.core.model.SleepStageType
import java.time.Instant

enum class HcRecordClass {
    STEPS,
    CALORIES_TOTAL,
    CALORIES_ACTIVE,
    EXERCISE,
    SLEEP,
    WEIGHT,
    HEART_RATE,
    RESTING_HEART_RATE,
}

/** Neutral view of a Health Connect record: no SDK type leaves `:core:healthconnect`. */
sealed interface HcRecord {
    val id: String
    val lastModified: Instant
    val originPackage: String
    val recordClass: HcRecordClass
}

data class HcStepsRecord(
    override val id: String,
    override val lastModified: Instant,
    override val originPackage: String,
    val start: Instant,
    val startOffsetSeconds: Int?,
    val end: Instant,
    val endOffsetSeconds: Int?,
    val count: Long,
) : HcRecord {
    override val recordClass: HcRecordClass = HcRecordClass.STEPS
}

enum class CaloriesKind { TOTAL, ACTIVE }

data class HcCaloriesRecord(
    override val id: String,
    override val lastModified: Instant,
    override val originPackage: String,
    val start: Instant,
    val startOffsetSeconds: Int?,
    val end: Instant,
    val endOffsetSeconds: Int?,
    val kcal: Double,
    val kind: CaloriesKind,
) : HcRecord {
    override val recordClass: HcRecordClass =
        if (kind == CaloriesKind.TOTAL) HcRecordClass.CALORIES_TOTAL else HcRecordClass.CALORIES_ACTIVE
}

data class HcExerciseRecord(
    override val id: String,
    override val lastModified: Instant,
    override val originPackage: String,
    val start: Instant,
    val startOffsetSeconds: Int?,
    val end: Instant,
    val endOffsetSeconds: Int?,
    val exerciseTypeCode: Int,
    val title: String?,
    val notes: String?,
) : HcRecord {
    override val recordClass: HcRecordClass = HcRecordClass.EXERCISE
}

data class HcSleepStage(
    val start: Instant,
    val end: Instant,
    val type: SleepStageType,
)

data class HcSleepRecord(
    override val id: String,
    override val lastModified: Instant,
    override val originPackage: String,
    val start: Instant,
    val startOffsetSeconds: Int?,
    val end: Instant,
    val endOffsetSeconds: Int?,
    val title: String?,
    val stages: List<HcSleepStage>,
) : HcRecord {
    override val recordClass: HcRecordClass = HcRecordClass.SLEEP
}

data class HcWeightRecord(
    override val id: String,
    override val lastModified: Instant,
    override val originPackage: String,
    val time: Instant,
    val offsetSeconds: Int?,
    val kg: Double,
) : HcRecord {
    override val recordClass: HcRecordClass = HcRecordClass.WEIGHT
}

data class HcHeartRateSample(
    val time: Instant,
    val bpm: Int,
)

data class HcHeartRateRecord(
    override val id: String,
    override val lastModified: Instant,
    override val originPackage: String,
    val start: Instant,
    val startOffsetSeconds: Int?,
    val end: Instant,
    val endOffsetSeconds: Int?,
    val samples: List<HcHeartRateSample>,
) : HcRecord {
    override val recordClass: HcRecordClass = HcRecordClass.HEART_RATE
}

data class HcRestingHeartRateRecord(
    override val id: String,
    override val lastModified: Instant,
    override val originPackage: String,
    val time: Instant,
    val offsetSeconds: Int?,
    val bpm: Int,
) : HcRecord {
    override val recordClass: HcRecordClass = HcRecordClass.RESTING_HEART_RATE
}
