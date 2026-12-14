package com.ruizurraca.healthmanager.core.testing

import com.ruizurraca.healthmanager.core.model.SleepStageType
import java.time.Instant

/**
 * Neutral test records: the same shape as the Health Connect DTOs, without any SDK type, so the sync
 * engine can be exercised on the JVM (SC-03).
 */
sealed interface TestRecord {
    val id: String
    val originPackage: String
    val lastModified: Instant
}

interface TestIntervalRecord : TestRecord {
    val startTime: Instant
    val startOffsetSeconds: Int?
    val endTime: Instant
    val endOffsetSeconds: Int?
}

interface TestInstantaneousRecord : TestRecord {
    val time: Instant
    val offsetSeconds: Int?
}

data class TestStepsRecord(
    override val id: String,
    override val startTime: Instant,
    override val startOffsetSeconds: Int?,
    override val endTime: Instant,
    override val endOffsetSeconds: Int?,
    override val originPackage: String,
    override val lastModified: Instant,
    val count: Long,
) : TestIntervalRecord

enum class TestCaloriesKind { TOTAL, ACTIVE }

data class TestCaloriesRecord(
    override val id: String,
    override val startTime: Instant,
    override val startOffsetSeconds: Int?,
    override val endTime: Instant,
    override val endOffsetSeconds: Int?,
    override val originPackage: String,
    override val lastModified: Instant,
    val kind: TestCaloriesKind,
    val kcal: Double,
) : TestIntervalRecord

data class TestExerciseRecord(
    override val id: String,
    override val startTime: Instant,
    override val startOffsetSeconds: Int?,
    override val endTime: Instant,
    override val endOffsetSeconds: Int?,
    override val originPackage: String,
    override val lastModified: Instant,
    val exerciseTypeCode: Int,
    val title: String?,
    val notes: String?,
) : TestIntervalRecord

data class TestSleepStage(
    val startTime: Instant,
    val endTime: Instant,
    val type: SleepStageType,
)

data class TestSleepRecord(
    override val id: String,
    override val startTime: Instant,
    override val startOffsetSeconds: Int?,
    override val endTime: Instant,
    override val endOffsetSeconds: Int?,
    override val originPackage: String,
    override val lastModified: Instant,
    val title: String?,
    val stages: List<TestSleepStage>,
) : TestIntervalRecord

data class TestWeightRecord(
    override val id: String,
    override val time: Instant,
    override val offsetSeconds: Int?,
    override val originPackage: String,
    override val lastModified: Instant,
    val kg: Double,
) : TestInstantaneousRecord

data class TestHeartRateSample(
    val time: Instant,
    val bpm: Int,
)

data class TestHeartRateRecord(
    override val id: String,
    override val time: Instant,
    override val offsetSeconds: Int?,
    override val originPackage: String,
    override val lastModified: Instant,
    val samples: List<TestHeartRateSample>,
) : TestInstantaneousRecord

data class TestRestingHeartRateRecord(
    override val id: String,
    override val time: Instant,
    override val offsetSeconds: Int?,
    override val originPackage: String,
    override val lastModified: Instant,
    val bpm: Int,
) : TestInstantaneousRecord
