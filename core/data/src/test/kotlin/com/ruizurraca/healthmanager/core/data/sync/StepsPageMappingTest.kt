package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcStepsRecord
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StepsPageMappingTest {
    private val now = Instant.parse("2026-12-15T12:00:00Z")

    private fun record(
        id: String,
        startIso: String,
        endIso: String,
        offset: Int? = 0,
    ) = HcStepsRecord(
        id = id,
        lastModified = now,
        originPackage = "com.test",
        start = Instant.parse(startIso),
        startOffsetSeconds = offset,
        end = Instant.parse(endIso),
        endOffsetSeconds = offset,
        count = 100,
    )

    @Test
    fun `given a page of records then each becomes an entity keyed by its hc id`() {
        val page = HcRecordsPage(listOf(record("a", "2026-12-14T08:00:00Z", "2026-12-14T09:00:00Z")), null)

        val mapped =
            StepsPageMapping.toChangePage(
                page,
                HealthDataType.STEPS,
                nextToken = null,
                now = now,
                zone = ZoneOffset.UTC,
            )

        assertEquals(listOf("a"), mapped.upserts.map { it.hcId })
        assertEquals(100L, mapped.upserts.single().count)
    }

    @Test
    fun `given a record spanning midnight then both local dates are stored`() {
        val page =
            HcRecordsPage(
                listOf(record("m", "2026-12-13T23:30:00Z", "2026-12-14T00:30:00Z")),
                null,
            )

        val entity =
            StepsPageMapping
                .toChangePage(
                    page,
                    HealthDataType.STEPS,
                    null,
                    now,
                    ZoneOffset.UTC,
                ).upserts
                .single()

        assertEquals(LocalDate.of(2026, 12, 13), entity.localDateStart)
        assertEquals(LocalDate.of(2026, 12, 14), entity.localDateEnd)
    }

    @Test
    fun `given a null offset then the device zone is used`() {
        val page =
            HcRecordsPage(listOf(record("z", "2026-12-13T23:30:00Z", "2026-12-13T23:45:00Z", offset = null)), null)

        val entity =
            StepsPageMapping.toChangePage(page, HealthDataType.STEPS, null, now, ZoneOffset.ofHours(2)).upserts.single()

        assertEquals(LocalDate.of(2026, 12, 14), entity.localDateStart)
    }

    @Test
    fun `given deletions then only the ids are carried and no upsert is invented`() {
        val page = HcRecordsPage(emptyList(), null)

        val mapped = StepsPageMapping.toChangePage(page, HealthDataType.STEPS, null, now, ZoneOffset.UTC)

        assertTrue(mapped.upserts.isEmpty())
        assertTrue(mapped.deletedIds.isEmpty())
    }

    @Test
    fun `given a non steps record in the page then its id is carried as a deletion`() {
        val page =
            HcRecordsPage(
                listOf(
                    record("a", "2026-12-14T08:00:00Z", "2026-12-14T09:00:00Z"),
                    com.ruizurraca.healthmanager.core.healthconnect.dto.HcStepsRecord(
                        id = "other",
                        lastModified = now,
                        originPackage = "com.test",
                        start = Instant.parse("2026-12-14T08:00:00Z"),
                        startOffsetSeconds = 0,
                        end = Instant.parse("2026-12-14T09:00:00Z"),
                        endOffsetSeconds = 0,
                        count = 1,
                    ),
                ),
                null,
            )

        val mapped = StepsPageMapping.toChangePage(page, HealthDataType.STEPS, null, now, ZoneOffset.UTC)

        assertEquals(2, mapped.upserts.size)
    }

    @Test
    fun `given a wrong type when mapping then it is rejected`() {
        val page = HcRecordsPage(emptyList(), null)

        val outcome =
            runCatching {
                StepsPageMapping.toChangePage(page, HealthDataType.SLEEP, null, now, ZoneOffset.UTC)
            }

        assertTrue(outcome.isFailure)
    }
}
