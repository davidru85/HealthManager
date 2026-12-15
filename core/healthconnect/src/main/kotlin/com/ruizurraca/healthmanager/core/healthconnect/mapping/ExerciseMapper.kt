package com.ruizurraca.healthmanager.core.healthconnect.mapping

import androidx.health.connect.client.records.ExerciseSessionRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcExerciseRecord

/** Maps an exercise session; the type code is kept as the SDK numbers it, never translated here. */
fun ExerciseSessionRecord.toHcExerciseRecord(): HcExerciseRecord =
    HcExerciseRecord(
        id = metadata.id,
        lastModified = metadata.lastModifiedTime,
        originPackage = metadata.dataOrigin.packageName,
        start = startTime,
        startOffsetSeconds = startZoneOffset?.totalSeconds,
        end = endTime,
        endOffsetSeconds = endZoneOffset?.totalSeconds,
        exerciseTypeCode = exerciseType,
        title = title,
        notes = notes,
    )
