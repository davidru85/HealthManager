package com.ruizurraca.healthmanager.feature.sleep

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSleepCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTodayUseCase
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSleepRepository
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

/** The Sleep card's ViewModel, owned by its type module (ADR-034). */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SleepCardViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val zone = { ZoneId.of("UTC") }
    private val observeToday = ObserveTodayUseCase(FakeClock(TestDates.NOW), zone)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(repository: FakeSleepRepository) =
        SleepCardViewModel(
            observeCard =
                ObserveSleepCardUseCase(
                    observeToday,
                    // A completed type, so the card reaches Content; NEVER_SYNCED maps to NoData.
                    FakeSyncRepository().apply {
                        typeStates.value =
                            mapOf(
                                com.ruizurraca.healthmanager.core.model.HealthDataType.SLEEP to
                                    com.ruizurraca.healthmanager.core.model.TypeSyncState(
                                        com.ruizurraca.healthmanager.core.model.HealthDataType.SLEEP,
                                        com.ruizurraca.healthmanager.core.model.TypePhase.UP_TO_DATE,
                                        lastSuccessAt = TestDates.NOW,
                                        lastError = null,
                                        importProgress = null,
                                    ),
                            )
                    },
                    repository,
                ),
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
    fun `given the use case emits content then the state is Content`() =
        runTest(dispatcher) {
            val repository = FakeSleepRepository()
            repository.data.value =
                listOf(
                    com.ruizurraca.healthmanager.core.model.SleepDay(
                        date = TestDates.TODAY,
                        night =
                            com.ruizurraca.healthmanager.core.model.SleepNight(
                                wakeDate = TestDates.TODAY,
                                start = TestDates.NOW.minusSeconds(8 * 3_600),
                                end = TestDates.NOW.minusSeconds(3_600),
                                inBed = java.time.Duration.ofHours(8),
                                asleep = java.time.Duration.ofHours(7),
                                awake = java.time.Duration.ofHours(1),
                                stageTotals = emptyMap(),
                                hasStages = false,
                                sessionIds = listOf("n1"),
                            ),
                        naps = emptyList(),
                    ),
                )

            val state =
                withTimeout(2_000) {
                    viewModel(repository).state.first { it is SleepCardUiState.Content }
                }

            assertTrue(state is SleepCardUiState.Content)
        }
}
