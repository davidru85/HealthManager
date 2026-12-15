package com.ruizurraca.healthmanager.core.healthconnect

import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.testing.populatedWithTestValues
import androidx.health.connect.client.units.Mass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.mapping.toHcWeightRecord
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
class WeightMapperTest {
    private val device = Device(Device.TYPE_UNKNOWN, manufacturer = null, model = null)

    @Test
    fun `given a weight record when mapping then the mass is in kilograms`() {
        val record =
            WeightRecord(
                time = Instant.parse("2020-12-15T10:00:00Z"),
                zoneOffset = ZoneOffset.ofHours(2),
                weight = Mass.kilograms(72.5),
                metadata =
                    Metadata.autoRecorded(device).populatedWithTestValues(
                        id = "w1",
                        dataOrigin = DataOrigin("com.test.scale"),
                        lastModifiedTime = Instant.parse("2020-12-15T12:00:00Z"),
                    ),
            )

        val dto = record.toHcWeightRecord()

        assertEquals("w1", dto.id)
        assertEquals("com.test.scale", dto.originPackage)
        assertEquals(72.5, dto.kg)
        assertEquals(7200, dto.offsetSeconds)
        assertEquals(HcRecordClass.WEIGHT, dto.recordClass)
    }

    @Test
    fun `given no offset then it stays null instead of being invented`() {
        val record =
            WeightRecord(
                time = Instant.parse("2020-12-15T10:00:00Z"),
                zoneOffset = null,
                weight = Mass.kilograms(80.0),
                metadata =
                    Metadata.autoRecorded(device).populatedWithTestValues(
                        id = "w2",
                        dataOrigin = DataOrigin("com.test.scale"),
                        lastModifiedTime = Instant.parse("2020-12-15T12:00:00Z"),
                    ),
            )

        assertNull(record.toHcWeightRecord().offsetSeconds)
    }
}
