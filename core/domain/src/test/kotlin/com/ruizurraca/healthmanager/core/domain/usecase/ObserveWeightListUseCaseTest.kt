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

/** The list's data: the `[Q7]` window, newest first, and null when the window is empty. */
class ObserveWeightListUseCaseTest {
    private val clock = FakeClock(Instant.parse("2026-12-15T12:00:00Z"))
    private val zone = ZoneId.of("UTC")
    private val sync = FakeSyncRepository()
    private val depths =
        com.ruizurraca.healthmanager.core.testing.fakes
            .FakeHistoryDepthStore()
    private val repository = FakeWeightRepository()
    private val useCase = ObserveWeightListUseCase(ObserveTodayUseCase(clock) { zone }, sync, repository, depths)

    private fun entry(
        id: String,
        start: String,
        kg: Double = 72.0,
    ) = WeightEntry(
        id = id,
        time = Instant.parse(start),
        offsetSeconds = 0,
        kg = kg,
        originPackage = "com.test",
        localDate = TestDates.day(15),
    )

    @Test
    fun `given two entries when listing then the newer time is first`() =
        runTest {
            repository.data.value =
                listOf(
                    entry("old", "2026-12-01T08:00:00Z"),
                    entry("new", "2026-12-14T08:00:00Z"),
                )

            useCase().test {
                assertEquals(listOf("new", "old"), awaitItem().content?.map { it.id })
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given no entry then content is null`() =
        runTest {
            useCase().test {
                assertNull(awaitItem().content)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given the list then it reads the Q7 window`() =
        runTest {
            useCase().test {
                assertEquals(TestDates.day(15).minusDays(30), repository.observed?.start)
                assertEquals(TestDates.day(15), repository.observed?.endInclusive)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given loaded three months when observed then the request starts eighty nine days before today`() =
        runTest {
            depths.setLoaded(
                com.ruizurraca.healthmanager.core.model.HealthDataType.WEIGHT,
                com.ruizurraca.healthmanager.core.model.HistoryDepth.THREE_MONTHS,
            )
            repository.observed = null

            useCase().test {
                assertEquals(TestDates.day(15).minusDays(90), repository.observed?.start)
                assertEquals(TestDates.day(15), repository.observed?.endInclusive)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
