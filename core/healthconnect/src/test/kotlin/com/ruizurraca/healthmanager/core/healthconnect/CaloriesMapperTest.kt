package com.ruizurraca.healthmanager.core.healthconnect

import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.testing.populatedWithTestValues
import androidx.health.connect.client.units.Energy
import com.ruizurraca.healthmanager.core.healthconnect.dto.CaloriesKind
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.mapping.toHcCaloriesRecord
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals

/** The two calorie classes are different SDK types but one data type; the kind must survive. */
@RunWith(RobolectricTestRunner::class)
class CaloriesMapperTest {
    private val device = Device(Device.TYPE_UNKNOWN, manufacturer = null, model = null)

    private fun metadata(
        id: String,
        lastModified: Instant = Instant.parse("2020-12-15T12:00:00Z"),
    ) = Metadata.autoRecorded(device).populatedWithTestValues(
        id = id,
        dataOrigin = DataOrigin("com.test.watch"),
        lastModifiedTime = lastModified,
    )

    @Test
    fun `given a total record when mapping then the total kind is kept`() {
        val record =
            TotalCaloriesBurnedRecord(
                startTime = Instant.parse("2020-12-15T10:00:00Z"),
                startZoneOffset = ZoneOffset.ofHours(1),
                endTime = Instant.parse("2020-12-15T11:00:00Z"),
                endZoneOffset = ZoneOffset.ofHours(1),
                energy = Energy.kilocalories(120.0),
                metadata = metadata("total-1"),
            )

        val dto = record.toHcCaloriesRecord()

        assertEquals("total-1", dto.id)
        assertEquals(CaloriesKind.TOTAL, dto.kind)
        assertEquals(HcRecordClass.CALORIES_TOTAL, dto.recordClass)
        assertEquals(120.0, dto.kcal)
        assertEquals(3600, dto.startOffsetSeconds)
    }

    @Test
    fun `given an active record when mapping then the active kind is kept`() {
        val record =
            ActiveCaloriesBurnedRecord(
                startTime = Instant.parse("2020-12-15T10:00:00Z"),
                startZoneOffset = null,
                endTime = Instant.parse("2020-12-15T11:00:00Z"),
                endZoneOffset = null,
                energy = Energy.kilocalories(80.0),
                metadata = metadata("active-1"),
            )

        val dto = record.toHcCaloriesRecord()

        assertEquals(CaloriesKind.ACTIVE, dto.kind)
        assertEquals(HcRecordClass.CALORIES_ACTIVE, dto.recordClass)
        assertEquals(80.0, dto.kcal)
        assertEquals(null, dto.startOffsetSeconds)
    }
}
