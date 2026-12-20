package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.domain.repository.AppLabelRepository
import com.ruizurraca.healthmanager.core.model.WeightEntry
import com.ruizurraca.healthmanager.core.testing.fakes.FakeWeightRepository
import kotlinx.coroutines.test.runTest
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The detail by id: previous entry, trend, source label, and null for a deleted id. */
class ObserveWeightDetailUseCaseTest {
    private val repository = FakeWeightRepository()

    private class Labels : AppLabelRepository {
        override fun labelFor(packageName: String): String =
            if (packageName == "com.fitbit.FitbitMobile") "Fitbit" else packageName
    }

    private val useCase = ObserveWeightDetailUseCase(repository, Labels())

    private fun entry(
        id: String,
        day: String,
        kg: Double,
        origin: String = "com.fitbit.FitbitMobile",
    ) = WeightEntry(
        id = id,
        time = Instant.parse("${day}T08:00:00Z"),
        offsetSeconds = 3600,
        kg = kg,
        originPackage = origin,
        localDate = LocalDate.parse(day),
    )

    private fun seed(vararg entries: WeightEntry) {
        repository.data.value = entries.toList()
        repository.sessions.value = entries.associateBy { it.id }
        repository.previous.value = entries.sortedBy { it.time }.zipWithNext().associate { (a, b) -> b.id to a }
    }

    @Test
    fun `given the newest entry when opening then the change is against the second newest`() =
        runTest {
            seed(entry("a", "2026-03-15", 80.0), entry("b", "2026-12-15", 75.0))

            useCase("b").test {
                val detail = awaitItem()!!
                assertEquals(-5.0, detail.change)
                assertEquals("a", detail.previous?.id)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given the oldest entry then previous is null and there is no change`() =
        runTest {
            seed(entry("a", "2026-03-15", 80.0))

            useCase("a").test {
                val detail = awaitItem()!!
                assertNull(detail.previous)
                assertNull(detail.change)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given the same instant on two entries then neither is the previous of the other`() =
        runTest {
            // The query is strictly before: an identical timestamp is not "previous".
            seed(entry("a", "2026-12-15", 80.0), entry("b", "2026-12-15", 75.0))

            useCase("b").test {
                assertNull(awaitItem()!!.previous)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given an unresolvable package then the source falls back to the package name`() =
        runTest {
            seed(entry("a", "2026-12-15", 75.0, origin = "com.example.tracker"))

            useCase("a").test {
                assertEquals("com.example.tracker", awaitItem()!!.sourceLabel)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a deleted id then null is emitted`() =
        runTest {
            useCase("missing").test {
                assertNull(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }
}
