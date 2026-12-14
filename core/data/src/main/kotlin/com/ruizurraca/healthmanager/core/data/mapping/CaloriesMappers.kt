package com.ruizurraca.healthmanager.core.data.mapping

import com.ruizurraca.healthmanager.core.database.entity.DailyCaloriesEntity
import com.ruizurraca.healthmanager.core.model.DailyCalories
import java.time.Instant

fun DailyCaloriesEntity.toDomain(): DailyCalories =
    DailyCalories(
        date = localDate,
        totalKcal = totalKcal,
        activeKcal = activeKcal,
        computedAt = Instant.ofEpochMilli(computedAtEpochMs),
    )
