package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.model.WeightEntry
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeWeightRepository
import kotlinx.coroutines.test.runTest
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ObserveWeightCardUseCaseTest {
    private val clock = FakeClock(Instant.parse("2026-12-15T12:00:00Z"))
    private val repository = FakeWeightRepository()
    private val useCase =
        ObserveWeightCardUseCase(
            ObserveTodayUseCase(clock) { ZoneId.of("UTC") },
            FakeSyncRepository(),
            repository,
        )

    private fun entry(
        id: String,
        kg: Double,
        time: Instant,
    ) = WeightEntry(
        id = id,
        time = time,
        offsetSeconds = 0,
        kg = kg,
        originPackage = "com.test.watch",
        localDate = TestDates.day(15),
    )

    @Test
    fun `given no latest then content is null`() =
        runTest {
            useCase().test {
                assertNull(awaitItem().content)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given several entries then the previous one is the entry before the latest`() =
        runTest {
            val older = entry("older", 72.7, Instant.parse("2026-12-13T08:00:00Z"))
            val latest = entry("latest", 72.4, Instant.parse("2026-12-15T08:00:00Z"))
            repository.data.value = listOf(older, latest)
            repository.latest.value = latest

            useCase().test {
                val content = awaitItem().content ?: error("expected content")
                assertEquals("latest", content.latest?.id)
                assertEquals("older", content.previous?.id)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a single entry then previous is null`() =
        runTest {
            val latest = entry("latest", 72.4, Instant.parse("2026-12-15T08:00:00Z"))
            repository.data.value = listOf(latest)
            repository.latest.value = latest

            useCase().test {
                assertNull(awaitItem().content?.previous)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
