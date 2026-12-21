package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSettingsRepository
import kotlinx.coroutines.test.runTest
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals

class HourlyBackfillRemoteTest {
    private val writer =
        object : HourlyWriter {
            override suspend fun drainSteps(pending: List<LocalDate>): Unit = throw android.os.RemoteException()

            override suspend fun drainCalories(
                pending: List<LocalDate>,
                recordClasses: Set<HcRecordClass>,
            ) = Unit
        }

    @Test
    fun `given a binder failure when backfilling then it resumes later instead of throwing`() =
        runTest {
            val backfill =
                HourlyBackfill(
                    writer = writer,
                    settings = FakeSettingsRepository(),
                    clock = Clock.fixed(Instant.parse("2026-12-16T12:00:00Z"), ZoneOffset.UTC),
                    grantedClasses = { emptySet() },
                )

            assertEquals(BackfillResult.RESUMED_CHUNK, backfill.runIfNeeded())
        }
}
