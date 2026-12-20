package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.model.WeightEntry
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeWeightRepository
import kotlinx.coroutines.test.runTest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The trend compares with the previous entry regardless of its age. The 30-day "recent" window was
 * also used to find the previous one, so a user who last weighed in 60 days ago saw no delta even
 * though `WeightSummary` documents one.
 */
class ObserveWeightCardTrendTest {
    private val clock = FakeClock(Instant.parse("2026-12-15T12:00:00Z"))
    private val weight = FakeWeightRepository()

    private fun entry(
        id: String,
        day: Int,
        kg: Double,
    ) = WeightEntry(
        id = id,
        time = LocalDate.of(2026, 12, day).atTime(8, 0).toInstant(java.time.ZoneOffset.UTC),
        offsetSeconds = 0,
        kg = kg,
        originPackage = "com.scale",
        localDate = LocalDate.of(2026, 12, day),
    )

    @Test
    fun `given the previous entry older than 30 days then it is still the trend's previous`() =
        runTest {
            // Latest today, previous 60 days ago: outside "recent", inside "newest".
            weight.data.value = emptyList()
            weight.latest.value = entry("new", 15, 70.0)
            val old = entry("old", 15, 72.0).copy(localDate = LocalDate.of(2026, 10, 16))
            val newer =
                object : com.ruizurraca.healthmanager.core.domain.repository.WeightRepository {
                    override fun observeEntries(days: ClosedRange<LocalDate>) = weight.data

                    override fun observeLatest() = weight.latest

                    override fun observeNewest(limit: Int) =
                        kotlinx.coroutines.flow.flowOf(listOf(weight.latest.value!!, old))

                    override fun observeEntry(id: String) = kotlinx.coroutines.flow.flowOf(null)

                    override fun observePreviousBefore(time: java.time.Instant) = kotlinx.coroutines.flow.flowOf(null)
                }
            val useCase =
                ObserveWeightCardUseCase(
                    ObserveTodayUseCase(clock) { ZoneId.of("UTC") },
                    FakeSyncRepository(),
                    newer,
                )

            useCase().test {
                val card = awaitItem()
                assertEquals(old.id, card.content?.previous?.id)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
