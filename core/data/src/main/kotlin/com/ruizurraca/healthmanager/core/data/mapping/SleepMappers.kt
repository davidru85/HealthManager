package com.ruizurraca.healthmanager.core.data.mapping

import com.ruizurraca.healthmanager.core.database.entity.SleepSessionWithStages
import com.ruizurraca.healthmanager.core.model.SleepSession
import com.ruizurraca.healthmanager.core.model.SleepStage
import com.ruizurraca.healthmanager.core.model.SleepStageType
import java.time.Instant

fun SleepSessionWithStages.toDomain(): SleepSession =
    SleepSession(
        id = session.hcId,
        title = session.title,
        start = Instant.ofEpochMilli(session.startEpochMs),
        startOffsetSeconds = session.startOffsetSeconds,
        end = Instant.ofEpochMilli(session.endEpochMs),
        endOffsetSeconds = session.endOffsetSeconds,
        originPackage = session.originPackage,
        wakeDate = session.wakeDate,
        stages =
            stages.map {
                SleepStage(
                    start = Instant.ofEpochMilli(it.startEpochMs),
                    end = Instant.ofEpochMilli(it.endEpochMs),
                    type = SleepStageType.valueOf(it.stageType),
                )
            },
    )
