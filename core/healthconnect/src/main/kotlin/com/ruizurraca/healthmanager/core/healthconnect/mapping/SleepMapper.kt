package com.ruizurraca.healthmanager.core.healthconnect.mapping

import androidx.health.connect.client.records.SleepSessionRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcSleepRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcSleepStage
import com.ruizurraca.healthmanager.core.model.SleepStageType

/** Maps a sleep session and its stages to the neutral DTO; the stage order is preserved. */
fun SleepSessionRecord.toHcSleepRecord(): HcSleepRecord =
    HcSleepRecord(
        id = metadata.id,
        lastModified = metadata.lastModifiedTime,
        originPackage = metadata.dataOrigin.packageName,
        start = startTime,
        startOffsetSeconds = startZoneOffset?.totalSeconds,
        end = endTime,
        endOffsetSeconds = endZoneOffset?.totalSeconds,
        title = title,
        stages = stages.map { it.toHcSleepStage() },
    )

private fun SleepSessionRecord.Stage.toHcSleepStage(): HcSleepStage =
    HcSleepStage(
        start = startTime,
        end = endTime,
        type =
            when (stage) {
                SleepSessionRecord.STAGE_TYPE_AWAKE -> SleepStageType.AWAKE
                SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED -> SleepStageType.AWAKE_IN_BED
                SleepSessionRecord.STAGE_TYPE_LIGHT -> SleepStageType.LIGHT
                SleepSessionRecord.STAGE_TYPE_DEEP -> SleepStageType.DEEP
                SleepSessionRecord.STAGE_TYPE_REM -> SleepStageType.REM
                SleepSessionRecord.STAGE_TYPE_SLEEPING -> SleepStageType.SLEEPING
                SleepSessionRecord.STAGE_TYPE_OUT_OF_BED -> SleepStageType.OUT_OF_BED
                SleepSessionRecord.STAGE_TYPE_UNKNOWN -> SleepStageType.UNKNOWN
                else -> SleepStageType.UNKNOWN
            },
    )
