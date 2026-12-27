package com.ruizurraca.healthmanager.core.healthconnect.mapping

import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.metadata.Metadata
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SessionAndHeartMapperTest {
    private val start = Instant.parse("2020-12-15T10:00:00Z")
    private val end = Instant.parse("2020-12-15T11:00:00Z")
    private val offset = ZoneOffset.ofHours(2)

    @Test
    fun `given an exercise session then type, title and offsets are copied`() {
        val dto =
            ExerciseSessionRecord(
                startTime = start,
                startZoneOffset = offset,
                endTime = end,
                endZoneOffset = null,
                metadata = Metadata.manualEntry(),
                exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
                title = "Run",
            ).toHcExerciseRecord()

        assertEquals(ExerciseSessionRecord.EXERCISE_TYPE_RUNNING, dto.exerciseTypeCode)
        assertEquals("Run", dto.title)
        assertEquals(7_200, dto.startOffsetSeconds)
        assertNull(dto.endOffsetSeconds)
    }

    @Test
    fun `given a heart rate series then every sample is copied in order`() {
        val dto =
            HeartRateRecord(
                startTime = start,
                startZoneOffset = offset,
                endTime = end,
                endZoneOffset = offset,
                samples = listOf(HeartRateRecord.Sample(start, 61), HeartRateRecord.Sample(start.plusSeconds(60), 72)),
                metadata = Metadata.manualEntry(),
            ).toHcHeartRateRecord()

        assertEquals(listOf(61, 72), dto.samples.map { it.bpm })
        assertEquals(listOf(start, start.plusSeconds(60)), dto.samples.map { it.time })
    }

    @Test
    fun `given a resting heart rate then value and offset are copied`() {
        val dto =
            RestingHeartRateRecord(
                time = start,
                zoneOffset = offset,
                beatsPerMinute = 52,
                metadata = Metadata.manualEntry(),
            ).toHcRestingHeartRateRecord()

        assertEquals(52, dto.bpm)
        assertEquals(7_200, dto.offsetSeconds)
    }
}
