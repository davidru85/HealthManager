package com.ruizurraca.healthmanager.core.healthconnect

import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.testing.populatedWithTestValues
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.mapping.toHcStepsRecord
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
class StepsMapperTest {
    private val device = Device(Device.TYPE_UNKNOWN, manufacturer = null, model = null)

    private fun record(
        id: String = "steps-1",
        origin: String = "com.test.watch",
        lastModified: Instant = Instant.parse("2020-12-15T12:00:00Z"),
        startOffset: ZoneOffset? = ZoneOffset.UTC,
        endOffset: ZoneOffset? = ZoneOffset.UTC,
    ) = StepsRecord(
        startTime = Instant.parse("2020-12-15T10:00:00Z"),
        startZoneOffset = startOffset,
        endTime = Instant.parse("2020-12-15T11:00:00Z"),
        endZoneOffset = endOffset,
        count = 1200,
        metadata =
            Metadata.autoRecorded(device).populatedWithTestValues(
                id = id,
                dataOrigin = DataOrigin(origin),
                lastModifiedTime = lastModified,
            ),
    )

    @Test
    fun `given a steps record when mapping then every field is copied`() {
        val dto = record().toHcStepsRecord()

        assertEquals("steps-1", dto.id)
        assertEquals("com.test.watch", dto.originPackage)
        assertEquals(Instant.parse("2020-12-15T12:00:00Z"), dto.lastModified)
        assertEquals(Instant.parse("2020-12-15T10:00:00Z"), dto.start)
        assertEquals(Instant.parse("2020-12-15T11:00:00Z"), dto.end)
        assertEquals(0, dto.startOffsetSeconds)
        assertEquals(1200, dto.count)
        assertEquals(HcRecordClass.STEPS, dto.recordClass)
    }

    @Test
    fun `given null offsets when mapping then they stay null`() {
        val dto = record(startOffset = null, endOffset = null).toHcStepsRecord()

        assertNull(dto.startOffsetSeconds)
        assertNull(dto.endOffsetSeconds)
    }

    @Test
    fun `given an origin package when mapping then it is copied unchanged`() {
        val dto = record(origin = "com.example.synthetic").toHcStepsRecord()

        assertEquals("com.example.synthetic", dto.originPackage)
    }
}
