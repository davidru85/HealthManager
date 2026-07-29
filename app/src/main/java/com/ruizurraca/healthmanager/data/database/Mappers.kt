package com.ruizurraca.healthmanager.data.database

import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.model.SyncMetadata

fun StepsEntity.toDomain() = HealthRecord.Steps(id, lastModifiedTime, packageName, startTime, endTime, count)
fun HealthRecord.Steps.toEntity() = StepsEntity(id, lastModifiedTime, packageName, startTime, endTime, count)

fun WeightEntity.toDomain() = HealthRecord.Weight(id, lastModifiedTime, packageName, time, weightKg)
fun HealthRecord.Weight.toEntity() = WeightEntity(id, lastModifiedTime, packageName, time, weightKg)

fun BodyFatEntity.toDomain() = HealthRecord.BodyFat(id, lastModifiedTime, packageName, time, percentage)
fun HealthRecord.BodyFat.toEntity() = BodyFatEntity(id, lastModifiedTime, packageName, time, percentage)

fun SleepEntity.toDomain() = HealthRecord.Sleep(id, lastModifiedTime, packageName, startTime, endTime, durationMinutes, stages)
fun HealthRecord.Sleep.toEntity() = SleepEntity(id, lastModifiedTime, packageName, startTime, endTime, durationMinutes, stages)

fun HeartRateEntity.toDomain() = HealthRecord.HeartRate(id, lastModifiedTime, packageName, startTime, endTime, minBpm, maxBpm, avgBpm, samples)
fun HealthRecord.HeartRate.toEntity() = HeartRateEntity(id, lastModifiedTime, packageName, startTime, endTime, minBpm, maxBpm, avgBpm, samples)

fun CaloriesEntity.toDomain() = HealthRecord.Calories(
    id, lastModifiedTime, packageName, startTime, endTime, calories,
    HealthRecord.Calories.CalorieType.valueOf(type)
)
fun HealthRecord.Calories.toEntity() = CaloriesEntity(id, lastModifiedTime, packageName, startTime, endTime, calories, type.name)

fun ExerciseEntity.toDomain() = HealthRecord.ExerciseActivity(id, lastModifiedTime, packageName, startTime, endTime, exerciseType, title, notes)
fun HealthRecord.ExerciseActivity.toEntity() = ExerciseEntity(id, lastModifiedTime, packageName, startTime, endTime, exerciseType, title, notes)

fun SyncMetadataEntity.toDomain() = SyncMetadata(
    category,
    SyncMetadata.SyncStatus.valueOf(lastFullSyncStatus),
    fullSyncStartBoundary,
    fullSyncEndBoundary,
    lastImportedTimeWindow,
    changesToken,
    lastIncrementalSyncTime,
    lastSyncFailureTime,
    lastSyncFailureReason
)
fun SyncMetadata.toEntity() = SyncMetadataEntity(
    category,
    lastFullSyncStatus.name,
    fullSyncStartBoundary,
    fullSyncEndBoundary,
    lastImportedTimeWindow,
    changesToken,
    lastIncrementalSyncTime,
    lastSyncFailureTime,
    lastSyncFailureReason
)
