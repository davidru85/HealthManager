package com.ruizurraca.healthmanager.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import java.time.Instant

@Entity(tableName = "steps_records")
data class StepsEntity(
    @PrimaryKey val id: String,
    val lastModifiedTime: Instant,
    val packageName: String,
    val startTime: Instant,
    val endTime: Instant,
    val count: Long
)

@Entity(tableName = "weight_records")
data class WeightEntity(
    @PrimaryKey val id: String,
    val lastModifiedTime: Instant,
    val packageName: String,
    val time: Instant,
    val weightKg: Double
)

@Entity(tableName = "body_fat_records")
data class BodyFatEntity(
    @PrimaryKey val id: String,
    val lastModifiedTime: Instant,
    val packageName: String,
    val time: Instant,
    val percentage: Double
)

@Entity(tableName = "sleep_sessions")
data class SleepEntity(
    @PrimaryKey val id: String,
    val lastModifiedTime: Instant,
    val packageName: String,
    val startTime: Instant,
    val endTime: Instant,
    val durationMinutes: Long,
    val stages: List<HealthRecord.SleepStage> = emptyList()
)

@Entity(tableName = "heart_rate_records")
data class HeartRateEntity(
    @PrimaryKey val id: String,
    val lastModifiedTime: Instant,
    val packageName: String,
    val startTime: Instant,
    val endTime: Instant,
    val minBpm: Int,
    val maxBpm: Int,
    val avgBpm: Int,
    val samples: List<HealthRecord.HeartRateSample>
)

@Entity(tableName = "calories_records")
data class CaloriesEntity(
    @PrimaryKey val id: String,
    val lastModifiedTime: Instant,
    val packageName: String,
    val startTime: Instant,
    val endTime: Instant,
    val calories: Double,
    val type: String // ACTIVE or BASAL
)

@Entity(tableName = "exercise_sessions")
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val lastModifiedTime: Instant,
    val packageName: String,
    val startTime: Instant,
    val endTime: Instant,
    val exerciseType: String,
    val title: String?,
    val notes: String?
)

@Entity(tableName = "sync_metadata")
data class SyncMetadataEntity(
    @PrimaryKey val category: String,
    val lastFullSyncStatus: String,
    val fullSyncStartBoundary: Instant?,
    val fullSyncEndBoundary: Instant?,
    val lastImportedTimeWindow: Instant?,
    val changesToken: String?,
    val lastIncrementalSyncTime: Instant?,
    val lastSyncFailureTime: Instant?,
    val lastSyncFailureReason: String?
)
