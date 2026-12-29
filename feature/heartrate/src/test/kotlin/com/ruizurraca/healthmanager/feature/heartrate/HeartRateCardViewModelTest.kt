package com.ruizurraca.healthmanager.feature.heartrate

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateCardUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTodayUseCase
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHeartRateRepository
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

/** The HeartRate card's ViewModel, owned by its type module (ADR-034). */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class HeartRateCardViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val zone = { ZoneId.of("UTC") }
    private val observeToday = ObserveTodayUseCase(FakeClock(TestDates.NOW), zone)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(repository: FakeHeartRateRepository) =
        HeartRateCardViewModel(
            observeCard =
                ObserveHeartRateCardUseCase(
                    observeToday,
                    FakeSyncRepository(),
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
            val repository = FakeHeartRateRepository()
            repository.data.value =
                listOf(
                    com.ruizurraca.healthmanager.core.model.HeartRateDaily(
                        date = TestDates.TODAY,
                        minBpm = 60,
                        avgBpm = 72,
                        maxBpm = 90,
                        restingBpm = null,
                        samplesCount = 1,
                        computedAt = TestDates.NOW,
                    ),
                )

            val state =
                withTimeout(2_000) {
                    viewModel(repository).state.first { it is HeartRateCardUiState.Content }
                }

            assertTrue(state is HeartRateCardUiState.Content)
        }
}
