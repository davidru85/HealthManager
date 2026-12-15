package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFailure
import com.ruizurraca.healthmanager.core.data.sync.weight.WeightPageMapping
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcWeightRecord
import com.ruizurraca.healthmanager.core.model.HealthDataType
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

/** One local date per sample, from its own offset or the injected zone. */
class WeightPageMappingTest {
    private val now = Instant.parse("2026-12-15T00:00:00Z")

    private fun record(offset: Int?) =
        HcWeightRecord(
            id = "w1",
            lastModified = Instant.parse("2026-12-14T09:00:00Z"),
            originPackage = "com.scale",
            time = Instant.parse("2026-12-14T23:30:00Z"),
            offsetSeconds = offset,
            kg = 72.5,
        )

    @Test
    fun `given an offset then the local date follows it`() {
        val page =
            WeightPageMapping.toChangePage(
                HcRecordsPage(listOf(record(3600)), null),
                HealthDataType.WEIGHT,
                "t1",
                now,
                ZoneOffset.UTC,
            )

        assertThat(
            page.upserts
                .single()
                .localDate
                .toString(),
        ).isEqualTo("2026-12-15")
        assertThat(page.upserts.single().weightKg).isEqualTo(72.5)
    }

    @Test
    fun `given no offset then the injected zone decides the date`() {
        val page =
            WeightPageMapping.toChangePage(
                HcRecordsPage(listOf(record(null)), null),
                HealthDataType.WEIGHT,
                "t1",
                now,
                java.time.ZoneId.of("Pacific/Kiritimati"),
            )

        assertThat(
            page.upserts
                .single()
                .localDate
                .toString(),
        ).isEqualTo("2026-12-15")
    }

    @Test
    fun `given a changes page with deletions then both are carried`() {
        val page =
            WeightPageMapping.changesToPage(
                HcChangesPage(listOf(record(0)), listOf("gone"), "t2", false, false),
                HealthDataType.WEIGHT,
                now,
                ZoneOffset.UTC,
            )

        assertThat(page.deletedIds).isEqualTo(listOf("gone"))
        assertThat(page.upserts.size).isEqualTo(1)
    }

    @Test
    fun `given an expired token then mapping fails`() {
        val outcome =
            runCatching {
                WeightPageMapping.changesToPage(
                    HcChangesPage(emptyList(), emptyList(), "t2", false, true),
                    HealthDataType.WEIGHT,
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
                WeightPageMapping.toChangePage(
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
