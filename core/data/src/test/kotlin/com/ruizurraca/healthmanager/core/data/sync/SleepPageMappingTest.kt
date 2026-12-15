package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFailure
import com.ruizurraca.healthmanager.core.data.sync.sleep.SleepPageMapping
import com.ruizurraca.healthmanager.core.domain.DayAssigner
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcSleepRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcSleepStage
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SleepStageType
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

/** The wake date is the session end's local date, and the stages ride with the session. */
class SleepPageMappingTest {
    private val now = Instant.parse("2026-12-15T00:00:00Z")
    private val mapping = SleepPageMapping(DayAssigner { ZoneOffset.UTC })

    private fun record(endOffset: Int?) =
        HcSleepRecord(
            id = "s1",
            lastModified = Instant.parse("2026-12-14T09:00:00Z"),
            originPackage = "com.watch",
            start = Instant.parse("2026-12-13T23:00:00Z"),
            startOffsetSeconds = 0,
            end = Instant.parse("2026-12-14T07:00:00Z"),
            endOffsetSeconds = endOffset,
            title = null,
            stages =
                listOf(
                    HcSleepStage(
                        start = Instant.parse("2026-12-13T23:00:00Z"),
                        end = Instant.parse("2026-12-14T01:00:00Z"),
                        type = SleepStageType.DEEP,
                    ),
                ),
        )

    @Test
    fun `given a session then the wake date is its end date`() {
        val page = mapping.toChangePage(HcRecordsPage(listOf(record(0)), null), HealthDataType.SLEEP, "t1", now)

        assertThat(
            page.upserts
                .single()
                .wakeDate
                .toString(),
        ).isEqualTo("2026-12-14")
    }

    @Test
    fun `given an end offset then it decides the wake date, not the start date`() {
        val page = mapping.toChangePage(HcRecordsPage(listOf(record(-36000)), null), HealthDataType.SLEEP, "t1", now)

        // 07:00Z at -10:00 is 21:00 of the 13th.
        assertThat(
            page.upserts
                .single()
                .wakeDate
                .toString(),
        ).isEqualTo("2026-12-13")
    }

    @Test
    fun `given a session then its stages are carried with it`() {
        val page = mapping.toChangePage(HcRecordsPage(listOf(record(0)), null), HealthDataType.SLEEP, "t1", now)

        val stages = page.stages.getValue("s1")
        assertThat(stages.size).isEqualTo(1)
        assertThat(stages.single().stageType).isEqualTo("DEEP")
    }

    @Test
    fun `given a changes page with a deletion then the id is carried`() {
        val page =
            mapping.changesToPage(
                HcChangesPage(listOf(record(0)), listOf("gone"), "t2", false, false),
                HealthDataType.SLEEP,
                now,
            )

        assertThat(page.deletedIds).isEqualTo(listOf("gone"))
    }

    @Test
    fun `given an expired token then mapping fails`() {
        val outcome =
            runCatching {
                mapping.changesToPage(
                    HcChangesPage(emptyList(), emptyList(), "t2", false, true),
                    HealthDataType.SLEEP,
                    now,
                )
            }

        assertThat(outcome.isFailure).isEqualTo(true)
    }

    @Test
    fun `given the wrong type then mapping is rejected`() {
        val outcome =
            runCatching {
                mapping.toChangePage(HcRecordsPage(emptyList(), null), HealthDataType.STEPS, null, now)
            }

        assertThat(outcome.isFailure).isEqualTo(true)
    }
}
