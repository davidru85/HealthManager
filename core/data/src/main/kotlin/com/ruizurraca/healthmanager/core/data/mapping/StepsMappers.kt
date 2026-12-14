package com.ruizurraca.healthmanager.core.data.mapping

import com.ruizurraca.healthmanager.core.database.entity.DailyStepsEntity
import com.ruizurraca.healthmanager.core.model.DailySteps
import java.time.Instant

fun DailyStepsEntity.toDomain(): DailySteps =
    DailySteps(
        date = localDate,
        total = total,
        computedAt = Instant.ofEpochMilli(computedAtEpochMs),
    )
