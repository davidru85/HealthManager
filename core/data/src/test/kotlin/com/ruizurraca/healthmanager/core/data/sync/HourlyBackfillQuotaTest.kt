package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSettingsRepository
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.assertEquals

class HourlyBackfillQuotaTest {
    private val writer =
        object : HourlyWriter {
            override suspend fun drainSteps(pending: List<LocalDate>) = error("rate limited")

            override suspend fun drainCalories(
                pending: List<LocalDate>,
                recordClasses: Set<HcRecordClass>,
            ) = Unit
        }

    @Test
    fun `given the platform rejects a chunk with IllegalStateException then the backfill resumes later`() =
        runTest {
            val backfill =
                HourlyBackfill(
                    writer = writer,
                    settings = FakeSettingsRepository(),
                    clock = Clock.fixed(Instant.parse("2026-12-15T10:00:00Z"), ZoneOffset.UTC),
                    grantedClasses = { setOf(HcRecordClass.CALORIES_TOTAL) },
                )

            assertEquals(BackfillResult.RESUMED_CHUNK, backfill.runIfNeeded())
        }
}
