package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.domain.repository.AppLabelRepository
import com.ruizurraca.healthmanager.core.model.ExerciseSession
import com.ruizurraca.healthmanager.core.model.ExerciseType
import com.ruizurraca.healthmanager.core.testing.fakes.FakeExerciseRepository
import kotlinx.coroutines.test.runTest
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The detail by id: the session or nothing, the type label, and the origin through the port. */
class ObserveExerciseDetailUseCaseTest {
    private val repository = FakeExerciseRepository()

    private class Labels : AppLabelRepository {
        override fun labelFor(packageName: String): String =
            if (packageName == "com.fitbit.FitbitMobile") "Fitbit" else packageName
    }

    private val useCase =
        ObserveExerciseDetailUseCase(
            repository,
            Labels(),
            { type -> if (type == ExerciseType.RUNNING) "Running" else "Exercise" },
        )

    private fun session(id: String = "e1") =
        ExerciseSession(
            id = id,
            exerciseTypeCode = 79,
            title = null,
            notes = null,
            start = Instant.parse("2026-12-15T08:00:00Z"),
            startOffsetSeconds = 0,
            end = Instant.parse("2026-12-15T08:40:00Z"),
            endOffsetSeconds = 0,
            originPackage = "com.fitbit.FitbitMobile",
            localDate = LocalDate.of(2026, 12, 15),
        )

    @Test
    fun `given the session id then the session and its labels are emitted`() =
        runTest {
            repository.sessions.value = mapOf("e1" to session())

            useCase("e1").test {
                val state = awaitItem()
                assertEquals(session(), state.session)
                assertEquals("Running", state.typeLabel)
                assertEquals("Fitbit", state.sourceLabel)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given an unknown id then session is null and the state says NoData`() =
        runTest {
            useCase("missing").test {
                val state = awaitItem()
                assertNull(state.session)
                assertEquals(ExerciseDetailPhase.NO_DATA, state.phase)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given an id deleted between the list and the tap then null arrives after the first value`() =
        runTest {
            repository.sessions.value = mapOf("e1" to session())

            useCase("e1").test {
                assertEquals("e1", awaitItem().session?.id)
                repository.sessions.value = emptyMap()
                assertNull(awaitItem().session)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given an unresolvable origin then the source falls back to the package name`() =
        runTest {
            repository.sessions.value =
                mapOf("e1" to session().copy(originPackage = "com.example.tracker"))

            useCase("e1").test {
                assertEquals("com.example.tracker", awaitItem().sourceLabel)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
