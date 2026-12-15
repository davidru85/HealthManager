package com.ruizurraca.healthmanager.core.healthconnect.mapping

import androidx.health.connect.client.records.WeightRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcWeightRecord

/** Maps an SDK weight sample to the neutral DTO; mass is converted once, here. */
fun WeightRecord.toHcWeightRecord(): HcWeightRecord =
    HcWeightRecord(
        id = metadata.id,
        lastModified = metadata.lastModifiedTime,
        originPackage = metadata.dataOrigin.packageName,
        time = time,
        offsetSeconds = zoneOffset?.totalSeconds,
        kg = weight.inKilograms,
    )
