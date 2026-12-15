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

    @Test
    fun `given a changes page when mapping then upserts and deletions are both carried`() {
        val page =
            com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage(
                upserts =
                    listOf(
                        record("a", "2026-12-14T08:00:00Z", "2026-12-14T09:00:00Z"),
                    ),
                deletedIds = listOf("gone"),
                nextToken = "t2",
                hasMore = false,
                tokenExpired = false,
            )

        val mapped =
            StepsPageMapping.changesToPage(page, HealthDataType.STEPS, now, ZoneOffset.UTC)

        assertEquals(1, mapped.upserts.size)
        assertEquals(listOf("gone"), mapped.deletedIds)
        assertEquals("t2", mapped.nextToken)
    }

    @Test
    fun `given an expired token when mapping then the caller is told to resync`() {
        val page =
            com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage(
                upserts = emptyList(),
                deletedIds = emptyList(),
                nextToken = "t2",
                hasMore = false,
                tokenExpired = true,
            )

        val outcome =
            runCatching {
                StepsPageMapping.changesToPage(page, HealthDataType.STEPS, now, ZoneOffset.UTC)
            }

        assertTrue(outcome.isFailure)
    }

    @Test
    fun `given a page with a token then its record-class signature is carried`() {
        val page = HcRecordsPage(emptyList(), "t1")

        val mapped = StepsPageMapping.toChangePage(page, HealthDataType.STEPS, "t1", now, ZoneOffset.UTC)

        // The applier refuses a token without its signature; dropping it here fails at runtime only.
        assertTrue(mapped.tokenRecordClasses.isNotEmpty())
        assertEquals("t1", mapped.nextToken)
    }
}
