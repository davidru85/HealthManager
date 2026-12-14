package com.ruizurraca.healthmanager.core.healthconnect.mapping

import androidx.health.connect.client.records.StepsRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcStepsRecord

/** Maps an SDK steps record to the neutral DTO; ids, origins and offsets are copied unchanged. */
fun StepsRecord.toHcStepsRecord(): HcStepsRecord =
    HcStepsRecord(
        id = metadata.id,
        lastModified = metadata.lastModifiedTime,
        originPackage = metadata.dataOrigin.packageName,
        start = startTime,
        startOffsetSeconds = startZoneOffset?.totalSeconds,
        end = endTime,
        endOffsetSeconds = endZoneOffset?.totalSeconds,
        count = count,
    )
