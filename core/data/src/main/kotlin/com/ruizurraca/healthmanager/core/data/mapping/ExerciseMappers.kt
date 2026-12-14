package com.ruizurraca.healthmanager.core.data.mapping

import com.ruizurraca.healthmanager.core.database.entity.ExerciseSessionEntity
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import java.time.Instant

fun ExerciseSessionEntity.toDomain(): ExerciseSession =
    ExerciseSession(
        id = hcId,
        exerciseTypeCode = exerciseType,
        title = title,
        notes = notes,
        start = Instant.ofEpochMilli(startEpochMs),
        startOffsetSeconds = startOffsetSeconds,
        end = Instant.ofEpochMilli(endEpochMs),
        endOffsetSeconds = endOffsetSeconds,
        originPackage = originPackage,
        localDate = localDateStart,
    )
