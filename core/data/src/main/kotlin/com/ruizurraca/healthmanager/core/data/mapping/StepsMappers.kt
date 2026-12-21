package com.ruizurraca.healthmanager.core.data.mapping

import com.ruizurraca.healthmanager.core.database.entity.DailyStepsEntity
import com.ruizurraca.healthmanager.core.database.entity.HourlyStepsEntity
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.HourlySteps
import java.time.Instant

fun DailyStepsEntity.toDomain(): DailySteps =
    DailySteps(
        date = localDate,
        total = total,
        computedAt = Instant.ofEpochMilli(computedAtEpochMs),
    )

fun HourlyStepsEntity.toDomain(): HourlySteps =
    HourlySteps(
        bucketStartEpochMs = bucketStartEpochMs,
        date = localDate,
        hour = hour,
        utcOffsetSeconds = utcOffsetSeconds,
        total = total,
    )
