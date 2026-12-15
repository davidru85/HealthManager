package com.ruizurraca.healthmanager.core.healthconnect.mapping

import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.CaloriesKind
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcCaloriesRecord

/** Maps the two SDK calorie records to the neutral DTO; the kind is the only thing they differ in. */
fun TotalCaloriesBurnedRecord.toHcCaloriesRecord(): HcCaloriesRecord = toDto(kind = CaloriesKind.TOTAL)

fun ActiveCaloriesBurnedRecord.toHcCaloriesRecord(): HcCaloriesRecord = toDto(kind = CaloriesKind.ACTIVE)

private fun TotalCaloriesBurnedRecord.toDto(kind: CaloriesKind): HcCaloriesRecord =
    HcCaloriesRecord(
        id = metadata.id,
        lastModified = metadata.lastModifiedTime,
        originPackage = metadata.dataOrigin.packageName,
        start = startTime,
        startOffsetSeconds = startZoneOffset?.totalSeconds,
        end = endTime,
        endOffsetSeconds = endZoneOffset?.totalSeconds,
        kcal = energy.inKilocalories,
        kind = kind,
    )

private fun ActiveCaloriesBurnedRecord.toDto(kind: CaloriesKind): HcCaloriesRecord =
    HcCaloriesRecord(
        id = metadata.id,
        lastModified = metadata.lastModifiedTime,
        originPackage = metadata.dataOrigin.packageName,
        start = startTime,
        startOffsetSeconds = startZoneOffset?.totalSeconds,
        end = endTime,
        endOffsetSeconds = endZoneOffset?.totalSeconds,
        kcal = energy.inKilocalories,
        kind = kind,
    )
