package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFailure
import com.ruizurraca.healthmanager.core.data.sync.calories.CaloriesPageMapping
import com.ruizurraca.healthmanager.core.healthconnect.dto.CaloriesKind
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcCaloriesRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.model.HealthDataType
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

/** Both local dates come from each record's own offset, falling back to the device zone. */
class CaloriesPageMappingTest {
    private val now = Instant.parse("2026-12-15T00:00:00Z")

    private fun record(offset: Int?) =
        HcCaloriesRecord(
            id = "c1",
            lastModified = Instant.parse("2026-12-14T09:00:00Z"),
            originPackage = "com.test",
            start = Instant.parse("2026-12-14T23:30:00Z"),
            startOffsetSeconds = offset,
            end = Instant.parse("2026-12-15T00:30:00Z"),
            endOffsetSeconds = offset,
            kcal = 120.0,
            kind = CaloriesKind.TOTAL,
        )

    @Test
    fun `given a record with an offset then the local dates follow it`() {
        val page =
            CaloriesPageMapping.toChangePage(
                HcRecordsPage(listOf(record(3600)), null),
                HealthDataType.CALORIES,
                "t1",
                now,
                ZoneOffset.UTC,
            )

        val entity = page.upserts.single()
        // 23:30Z at +01:00 is 00:30 of the 15th; 00:30Z is 01:30 of the 15th.
        assertThat(entity.localDateStart.toString()).isEqualTo("2026-12-15")
        assertThat(entity.localDateEnd.toString()).isEqualTo("2026-12-15")
        assertThat(entity.kind).isEqualTo("TOTAL")
    }

    @Test
    fun `given a record without an offset then the device zone is used`() {
        val page =
            CaloriesPageMapping.toChangePage(
                HcRecordsPage(listOf(record(null)), null),
                HealthDataType.CALORIES,
                "t1",
                now,
                java.time.ZoneId.of("Pacific/Kiritimati"),
            )

        // +14:00 makes 23:30Z already the 15th.
        assertThat(
            page.upserts
                .single()
                .localDateStart
                .toString(),
        ).isEqualTo("2026-12-15")
    }

    @Test
    fun `given a changes page with a deletion then the id is carried`() {
        val page =
            CaloriesPageMapping.changesToPage(
                HcChangesPage(
                    upserts = listOf(record(0)),
                    deletedIds = listOf("gone"),
                    nextToken = "t2",
                    hasMore = false,
                    tokenExpired = false,
                ),
                HealthDataType.CALORIES,
                now,
                ZoneOffset.UTC,
            )

        assertThat(page.deletedIds).isEqualTo(listOf("gone"))
        assertThat(page.upserts.size).isEqualTo(1)
        assertThat(page.nextToken).isEqualTo("t2")
    }

    @Test
    fun `given an expired token then mapping fails instead of applying half a page`() {
        val outcome =
            runCatching {
                CaloriesPageMapping.changesToPage(
                    HcChangesPage(emptyList(), emptyList(), "t2", false, tokenExpired = true),
                    HealthDataType.CALORIES,
                    now,
                    ZoneOffset.UTC,
                )
            }

        assertThat(outcome.isFailure).isEqualTo(true)
    }

    @Test
    fun `given the wrong type then mapping is rejected`() {
        val outcome =
            runCatching {
                CaloriesPageMapping.toChangePage(
                    HcRecordsPage(emptyList(), null),
                    HealthDataType.STEPS,
                    null,
                    now,
                    ZoneOffset.UTC,
                )
            }

        assertThat(outcome.isFailure).isEqualTo(true)
    }
}
