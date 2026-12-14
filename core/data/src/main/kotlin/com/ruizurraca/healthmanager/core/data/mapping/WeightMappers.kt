package com.ruizurraca.healthmanager.core.data.mapping

import com.ruizurraca.healthmanager.core.database.entity.WeightRecordEntity
import com.ruizurraca.healthmanager.core.model.WeightEntry
import java.time.Instant

fun WeightRecordEntity.toDomain(): WeightEntry =
    WeightEntry(
        id = hcId,
        time = Instant.ofEpochMilli(timeEpochMs),
        offsetSeconds = zoneOffsetSeconds,
        kg = weightKg,
        originPackage = originPackage,
        localDate = localDate,
    )
