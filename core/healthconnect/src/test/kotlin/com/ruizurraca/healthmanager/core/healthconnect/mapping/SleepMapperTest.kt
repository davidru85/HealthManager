package com.ruizurraca.healthmanager.core.healthconnect.mapping

import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.metadata.Metadata
import com.ruizurraca.healthmanager.core.model.SleepStageType
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals

class SleepMapperTest {
    @Test
    fun `given an awake in bed stage then it keeps its type`() {
        val start = Instant.parse("2020-12-15T00:00:00Z")
        val end = Instant.parse("2020-12-15T01:00:00Z")
        val record =
            SleepSessionRecord(
                startTime = start,
                startZoneOffset = ZoneOffset.UTC,
                endTime = end,
                endZoneOffset = ZoneOffset.UTC,
                metadata = Metadata.manualEntry(),
                stages = listOf(SleepSessionRecord.Stage(start, end, SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED)),
            )

        assertEquals(
            SleepStageType.AWAKE_IN_BED,
            record
                .toHcSleepRecord()
                .stages
                .single()
                .type,
        )
    }
}
