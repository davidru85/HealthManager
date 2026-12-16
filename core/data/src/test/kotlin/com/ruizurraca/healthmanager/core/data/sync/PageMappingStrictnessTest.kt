package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.healthconnect.dto.HcCaloriesRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcStepsRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcWeightRecord
import com.ruizurraca.healthmanager.core.model.HealthDataType
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * A record page never carries deletions. Treating a foreign class as an id to delete would remove a
 * record the response did not ask to remove — the worst possible reading of an unexpected value.
 * The mapping refuses instead, so a real contract change is a loud failure, not silent data loss.
 */
class PageMappingStrictnessTest {
    private val now = Instant.parse("2026-12-16T12:00:00Z")
    private val zone = ZoneId.of("UTC")

    /** A steps record is a valid record and an invalid calorie/weight one: a perfect foreign class. */
    private fun foreignPage(): HcRecordsPage {
        val steps =
            HcStepsRecord(
                id = "foreign",
                lastModified = now,
                originPackage = "com.test",
                start = now,
                startOffsetSeconds = 0,
                end = now,
                endOffsetSeconds = 0,
                count = 10,
            )
        return HcRecordsPage(records = listOf<HcRecord>(steps), nextPageToken = null)
    }

    @Test
    fun `given a foreign class in a weight page then the mapping refuses`() {
        val error =
            assertFailsWith<IllegalArgumentException> {
                com.ruizurraca.healthmanager.core.data.sync.weight.WeightPageMapping.toChangePage(
                    foreignPage(),
                    HealthDataType.WEIGHT,
                    null,
                    now,
                    zone,
                )
            }

        assertTrue(error.message.orEmpty().contains("weight"))
    }

    @Test
    fun `given a foreign class in a calories page then the mapping refuses`() {
        assertFailsWith<IllegalArgumentException> {
            com.ruizurraca.healthmanager.core.data.sync.calories.CaloriesPageMapping.toChangePage(
                foreignPage(),
                HealthDataType.CALORIES,
                null,
                now,
                zone,
            )
        }
    }

    @Test
    fun `given a foreign class in a steps page then the mapping refuses`() {
        val weight =
            HcWeightRecord(
                id = "foreign",
                lastModified = now,
                originPackage = "com.test",
                time = now,
                offsetSeconds = 0,
                kg = 70.0,
            )
        val page = HcRecordsPage(records = listOf<HcRecord>(weight), nextPageToken = null)

        assertFailsWith<IllegalArgumentException> {
            StepsPageMapping.toChangePage(page, HealthDataType.STEPS, null, now, zone)
        }
    }

    @Test
    fun `given a valid page then nothing is reported deleted`() {
        val weight =
            HcWeightRecord(
                id = "w1",
                lastModified = now,
                originPackage = "com.test",
                time = now,
                offsetSeconds = 0,
                kg = 70.0,
            )
        val page = HcRecordsPage(records = listOf<HcRecord>(weight), nextPageToken = null)

        val mapped =
            com.ruizurraca.healthmanager.core.data.sync.weight.WeightPageMapping.toChangePage(
                page,
                HealthDataType.WEIGHT,
                null,
                now,
                zone,
            )

        // The old code would have derived deletions from anything that was not a weight record; a
        // valid page must report none at all.
        assertTrue(mapped.deletedIds.isEmpty())
        assertTrue(mapped.upserts.isNotEmpty())
    }
}
