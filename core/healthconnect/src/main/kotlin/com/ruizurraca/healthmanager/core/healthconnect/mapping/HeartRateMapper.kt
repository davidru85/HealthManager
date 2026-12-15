package com.ruizurraca.healthmanager.core.healthconnect.mapping

import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcHeartRateRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcHeartRateSample
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRestingHeartRateRecord

/** Maps a heart-rate series and its samples; the sample order is preserved. */
fun HeartRateRecord.toHcHeartRateRecord(): HcHeartRateRecord =
    HcHeartRateRecord(
        id = metadata.id,
        lastModified = metadata.lastModifiedTime,
        originPackage = metadata.dataOrigin.packageName,
        start = startTime,
        startOffsetSeconds = startZoneOffset?.totalSeconds,
        end = endTime,
        endOffsetSeconds = endZoneOffset?.totalSeconds,
        samples = samples.map { HcHeartRateSample(time = it.time, bpm = it.beatsPerMinute.toInt()) },
    )

/** Resting heart rate is a separate record type and is stored separately (no series). */
fun RestingHeartRateRecord.toHcRestingHeartRateRecord(): HcRestingHeartRateRecord =
    HcRestingHeartRateRecord(
        id = metadata.id,
        lastModified = metadata.lastModifiedTime,
        originPackage = metadata.dataOrigin.packageName,
        time = time,
        offsetSeconds = zoneOffset?.totalSeconds,
        bpm = beatsPerMinute.toInt(),
    )
