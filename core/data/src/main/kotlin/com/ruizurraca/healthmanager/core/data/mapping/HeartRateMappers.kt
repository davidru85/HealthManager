package com.ruizurraca.healthmanager.core.data.mapping

import com.ruizurraca.healthmanager.core.database.entity.DailyHeartRateEntity
import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import java.time.Instant

fun DailyHeartRateEntity.toDomain(): HeartRateDaily =
    HeartRateDaily(
        date = localDate,
        minBpm = minBpm,
        avgBpm = avgBpm,
        maxBpm = maxBpm,
        restingBpm = restingBpm,
        samplesCount = samplesCount,
        computedAt = Instant.ofEpochMilli(computedAtEpochMs),
    )
