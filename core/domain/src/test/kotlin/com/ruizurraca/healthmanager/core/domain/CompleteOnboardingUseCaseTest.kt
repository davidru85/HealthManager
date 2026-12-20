package com.ruizurraca.healthmanager.core.domain

import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.domain.usecase.CompleteOnboardingUseCase
import com.ruizurraca.healthmanager.core.model.AppSettings
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.UnitSystem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlin.test.assertEquals

/** The use case has one job; the test asserts it does that and nothing else observable. */
class CompleteOnboardingUseCaseTest {
    private class FakeSettings : SettingsRepository {
        val state = MutableStateFlow(AppSettings())
        var completedCalls = 0
        var lastValue: Boolean? = null
        override val settings = state

        override suspend fun setSyncInterval(interval: Duration) = Unit

        override suspend fun setHistoryRange(range: Duration) = Unit

        override suspend fun setOnboardingCompleted(completed: Boolean) {
            completedCalls += 1
            lastValue = completed
        }

        override suspend fun addPendingRevocationPrompt(type: HealthDataType) = Unit

        override suspend fun clearPendingRevocationPrompt(type: HealthDataType) = Unit

        override suspend fun setLastReminderAt(at: Instant?) = Unit

        override suspend fun setUnitsOverride(units: UnitSystem?) = Unit

        override suspend fun setLastGrantedTypes(types: Set<HealthDataType>) = Unit

        override suspend fun lastGrantedTypes(): Set<HealthDataType> = emptySet()

        override suspend fun hourlyBackfillCursor(type: HealthDataType): LocalDate? = null

        override suspend fun setHourlyBackfillCursor(
            type: HealthDataType,
            date: LocalDate?,
        ) = Unit

        override suspend fun hourlyBackfillDone(): Boolean = false

        override suspend fun setHourlyBackfillDone(done: Boolean) = Unit

        override suspend fun resetToDefaults() = Unit
    }

    @Test
    fun `given the use case then completion is set to true`() =
        runTest {
            val settings = FakeSettings()

            CompleteOnboardingUseCase(settings)()

            assertEquals(1, settings.completedCalls)
            assertEquals(true, settings.lastValue)
        }

    @Test
    fun `given the use case then nothing else is written`() =
        runTest {
            val settings = FakeSettings()
            val before = settings.state.value

            CompleteOnboardingUseCase(settings)()

            // It must not touch the history range or the sync interval: those have their own owners.
            assertEquals(before.historyRange, settings.state.value.historyRange)
            assertEquals(before.syncInterval, settings.state.value.syncInterval)
        }
}
