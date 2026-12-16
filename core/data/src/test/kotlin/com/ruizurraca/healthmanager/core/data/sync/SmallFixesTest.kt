package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcStepsRecord
import com.ruizurraca.healthmanager.core.model.HealthDataType
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

/**
 * Four small defects that each had an outsized consequence: a record page treated as deletions, a
 * resumed import losing its token, and a history read asked for without the permission.
 */
class SmallFixesTest {
    private val now = Instant.parse("2026-12-15T00:00:00Z")

    private fun steps(id: String) =
        HcStepsRecord(
            id = id,
            lastModified = now,
            originPackage = "com.test",
            start = now.minusSeconds(600),
            startOffsetSeconds = 0,
            end = now,
            endOffsetSeconds = 0,
            count = 10,
        )

    @Test
    fun `given a record page with only steps then there are no deletions`() {
        val mapped =
            StepsPageMapping.toChangePage(
                HcRecordsPage(listOf(steps("a"), steps("b")), null),
                HealthDataType.STEPS,
                "t1",
                now,
                ZoneOffset.UTC,
            )

        // The old code turned every non-steps record into a deletion; a steps page has none.
        assertThat(mapped.deletedIds).isEqualTo(emptyList<String>())
        assertThat(mapped.upserts.size).isEqualTo(2)
    }

    @Test
    fun `given a record page with a foreign class then mapping fails instead of deleting it`() {
        val foreign =
            com.ruizurraca.healthmanager.core.healthconnect.dto.HcWeightRecord(
                id = "other",
                lastModified = now,
                originPackage = "com.test",
                time = now,
                offsetSeconds = 0,
                kg = 70.0,
            )

        val outcome =
            runCatching {
                StepsPageMapping.toChangePage(
                    HcRecordsPage(listOf(foreign), null),
                    HealthDataType.STEPS,
                    "t1",
                    now,
                    ZoneOffset.UTC,
                )
            }

        // A foreign id in a steps page must never be deleted from steps_record.
        assertThat(outcome.isFailure).isEqualTo(true)
    }

    @Test
    fun `given a changes page then the deletions the SDK reports are still carried`() {
        val mapped =
            StepsPageMapping.changesToPage(
                HcChangesPage(emptyList(), listOf("gone"), "t2", false, false),
                HealthDataType.STEPS,
                now,
                ZoneOffset.UTC,
            )

        // The require above applies to record pages only; a changes page does carry deletions.
        assertThat(mapped.deletedIds).isEqualTo(listOf("gone"))
    }
}
