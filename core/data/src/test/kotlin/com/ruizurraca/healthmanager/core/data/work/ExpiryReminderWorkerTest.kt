package com.ruizurraca.healthmanager.core.data.work

import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import assertk.assertThat
import assertk.assertions.isEqualTo
import com.ruizurraca.healthmanager.core.data.notification.ReminderNotifier
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.model.AppSettings
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.UnitSystem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** The worker decides show-or-not from Room plus settings; it never reads the coordinator's flow. */
@RunWith(RobolectricTestRunner::class)
class ExpiryReminderWorkerTest {
    private val now = Instant.parse("2026-12-15T12:00:00Z")

    private class FakeSettings : SettingsRepository {
        val state = MutableStateFlow(AppSettings())
        var storedReminder: Instant? = null

        override val settings = state

        override suspend fun setSyncInterval(interval: Duration) = Unit

        override suspend fun setHistoryRange(range: Duration) = Unit

        override suspend fun setOnboardingCompleted(completed: Boolean) = Unit

        override suspend fun addPendingRevocationPrompt(type: HealthDataType) = Unit

        override suspend fun clearPendingRevocationPrompt(type: HealthDataType) = Unit

        override suspend fun setLastReminderAt(at: Instant?) {
            storedReminder = at
        }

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

    private class FakeNotifier(
        var enabled: Boolean = true,
    ) : ReminderNotifier {
        var shown = 0

        override fun areEnabled(): Boolean = enabled

        override fun show() {
            shown += 1
        }
    }

    private fun worker(
        lastSuccess: Instant?,
        lastReminder: Instant? = null,
        notifier: FakeNotifier = FakeNotifier(),
        settings: FakeSettings = FakeSettings(),
    ): ExpiryReminderWorker {
        settings.state.value = AppSettings(lastReminderAt = lastReminder)
        val context = RuntimeEnvironment.getApplication()
        val factory =
            object : androidx.work.WorkerFactory() {
                override fun createWorker(
                    appContext: android.content.Context,
                    workerClassName: String,
                    workerParameters: WorkerParameters,
                ): ListenableWorker =
                    ExpiryReminderWorker(
                        appContext,
                        workerParameters,
                        lastSuccess = LastSyncSuccessReader { lastSuccess },
                        settings = settings,
                        notifier = notifier,
                        clock = Clock.fixed(now, ZoneOffset.UTC),
                    )
            }
        return androidx.work.testing.TestListenableWorkerBuilder
            .from(context, ExpiryReminderWorker::class.java)
            .setWorkerFactory(factory)
            .build()
    }

    @Test
    fun `given a due reminder and notifications enabled then it shows and stores the time`() =
        runTest {
            val notifier = FakeNotifier()
            val settings = FakeSettings()
            val w = worker(lastSuccess = now.minus(Duration.ofDays(26)), notifier = notifier, settings = settings)

            val result = w.doWork()

            assertThat(result).isEqualTo(ListenableWorker.Result.success())
            assertThat(notifier.shown).isEqualTo(1)
            assertThat(settings.storedReminder).isEqualTo(now)
        }

    @Test
    fun `given a due reminder but notifications disabled then nothing is shown or stored`() =
        runTest {
            val notifier = FakeNotifier(enabled = false)
            val settings = FakeSettings()
            val w = worker(lastSuccess = now.minus(Duration.ofDays(26)), notifier = notifier, settings = settings)

            w.doWork()

            assertThat(notifier.shown).isEqualTo(0)
            assertThat(settings.storedReminder).isEqualTo(null)
        }

    @Test
    fun `given a fresh sync then nothing happens`() =
        runTest {
            val notifier = FakeNotifier()
            val w = worker(lastSuccess = now.minus(Duration.ofHours(2)), notifier = notifier)

            w.doWork()

            assertThat(notifier.shown).isEqualTo(0)
        }

    @Test
    fun `given no success at all then nothing happens`() =
        runTest {
            val notifier = FakeNotifier()
            val w = worker(lastSuccess = null, notifier = notifier)

            w.doWork()

            assertThat(notifier.shown).isEqualTo(0)
        }

    @Test
    fun `given a reminder six days old then nothing happens`() =
        runTest {
            val notifier = FakeNotifier()
            val w =
                worker(
                    lastSuccess = now.minus(Duration.ofDays(30)),
                    lastReminder = now.minus(Duration.ofDays(6)),
                    notifier = notifier,
                )

            w.doWork()

            assertThat(notifier.shown).isEqualTo(0)
        }
}
