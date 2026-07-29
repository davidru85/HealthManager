package com.ruizurraca.healthmanager.presentation.viewmodel

import com.ruizurraca.healthmanager.data.health.HealthConnectDataSource
import com.ruizurraca.healthmanager.domain.model.HealthRecord
import com.ruizurraca.healthmanager.domain.usecase.GetHealthDataUseCase
import com.ruizurraca.healthmanager.domain.usecase.SyncHealthDataUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.assertEquals
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val healthConnectDataSource: HealthConnectDataSource = mockk(relaxed = true)
    private val syncHealthDataUseCase: SyncHealthDataUseCase = mockk(relaxed = true)
    private val getHealthDataUseCase: GetHealthDataUseCase = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        
        every { getHealthDataUseCase.getSteps() } returns flowOf(emptyList())
        every { getHealthDataUseCase.getWeight() } returns flowOf(emptyList())
        every { getHealthDataUseCase.getSleep() } returns flowOf(emptyList())
        every { getHealthDataUseCase.getHeartRate() } returns flowOf(emptyList())
        every { getHealthDataUseCase.getCalories() } returns flowOf(emptyList())
        every { getHealthDataUseCase.getExercise() } returns flowOf(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initChecksPermissionsCorrectly() {
        every { healthConnectDataSource.getClient() } returns null
        
        val viewModel = DashboardViewModel(
            healthConnectDataSource,
            syncHealthDataUseCase,
            getHealthDataUseCase
        )
        
        testDispatcher.scheduler.runCurrent()
        // After the permission check resolves with no client, status is a definite false
        // (not the initial null "still checking" state).
        assertEquals(false, viewModel.hasPermissions.value)
    }

    @Test
    fun dashboardStateCalculatesTotalsCorrectly() {
        val zone = ZoneId.systemDefault()
        val now = Instant.now()
        val todayStart = LocalDate.now(zone).atStartOfDay(zone).toInstant()
        val yesterday = todayStart.minus(1, ChronoUnit.DAYS)

        val steps = listOf(
            HealthRecord.Steps("s1", now, "pkg", todayStart.plusSeconds(100), todayStart.plusSeconds(200), 1000),
            HealthRecord.Steps("s2", now, "pkg", yesterday, yesterday.plusSeconds(100), 500)
        )
        
        val heartRate = listOf(
            HealthRecord.HeartRate("h1", now, "pkg", todayStart.plusSeconds(300), todayStart.plusSeconds(400), 60, 80, 70, emptyList()),
            HealthRecord.HeartRate("h2", now, "pkg", yesterday, yesterday.plusSeconds(100), 50, 70, 60, emptyList())
        )

        val sleepStages = listOf(
            HealthRecord.SleepStage(HealthRecord.SleepStageType.LIGHT, todayStart, todayStart.plusSeconds(3600), 60),
            HealthRecord.SleepStage(HealthRecord.SleepStageType.AWAKE, todayStart.plusSeconds(3600), todayStart.plusSeconds(4200), 10)
        )
        val sleep = listOf(
            HealthRecord.Sleep("sl1", now, "pkg", todayStart, todayStart.plusSeconds(4200), 70, sleepStages)
        )

        every { getHealthDataUseCase.getSteps() } returns flowOf(steps)
        every { getHealthDataUseCase.getHeartRate() } returns flowOf(heartRate)
        every { getHealthDataUseCase.getSleep() } returns flowOf(sleep)

        val viewModel = DashboardViewModel(
            healthConnectDataSource,
            syncHealthDataUseCase,
            getHealthDataUseCase
        )

        testDispatcher.scheduler.runCurrent()
        val state = viewModel.dashboardState.value

        assertEquals(1000L, state.stepsToday)
        assertEquals(70, state.avgHeartRate) // Only today's HR
        assertEquals(60L, state.lastSessionSleepMinutes) // Only LIGHT stage
    }
}
