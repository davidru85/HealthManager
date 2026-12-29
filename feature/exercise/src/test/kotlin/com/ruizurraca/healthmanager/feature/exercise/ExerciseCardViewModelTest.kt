package com.ruizurraca.healthmanager.feature.exercise

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveExerciseCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTodayUseCase
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeExerciseRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.ZoneId
import java.util.Locale
import kotlin.test.assertTrue

/** The exercise card's ViewModel, owned by its type module (ADR-034). */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class ExerciseCardViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val zone = { ZoneId.of("UTC") }
    private val observeToday = ObserveTodayUseCase(FakeClock(TestDates.NOW), zone)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(repository: FakeExerciseRepository) =
        ExerciseCardViewModel(
            observeCard = ObserveExerciseCardUseCase(observeToday, FakeSyncRepository(), repository),
            formatters =
                Formatters(
                    object : LocaleProvider {
                        override fun locale(): Locale = Locale.US

                        override fun region(): String = "US"
                    },
                    deviceZone = zone,
                ),
        )

    @Test
    fun `given the use case emits a session then the state is Content`() =
        runTest(dispatcher) {
            val repository = FakeExerciseRepository()
            repository.data.value =
                listOf(
                    com.ruizurraca.healthmanager.core.model.ExerciseSession(
                        id = "e1",
                        exerciseTypeCode = 8,
                        title = "Run",
                        notes = null,
                        start = TestDates.NOW.minusSeconds(3_600),
                        startOffsetSeconds = 0,
                        end = TestDates.NOW.minusSeconds(1_800),
                        endOffsetSeconds = 0,
                        originPackage = "com.watch",
                        localDate = TestDates.TODAY,
                    ),
                )

            val state =
                withTimeout(2_000) {
                    viewModel(repository).state.first { it is ExerciseCardUiState.Content }
                }

            assertTrue(state is ExerciseCardUiState.Content)
        }
}
