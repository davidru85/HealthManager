package com.ruizurraca.healthmanager.core.data.wipe

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.data.settings.SettingsRepositoryImpl
import com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator
import com.ruizurraca.healthmanager.core.data.sync.SyncRunner
import com.ruizurraca.healthmanager.core.data.work.ReminderScheduler
import com.ruizurraca.healthmanager.core.data.work.RetentionScheduler
import com.ruizurraca.healthmanager.core.data.work.SyncScheduler
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseOpener
import com.ruizurraca.healthmanager.core.database.access.LazyDatabaseAccess
import com.ruizurraca.healthmanager.core.database.entity.HourlyCaloriesEntity
import com.ruizurraca.healthmanager.core.database.entity.HourlyStepsEntity
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncReport
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@RunWith(RobolectricTestRunner::class)
class DataWiperHourlyTest {
    private val day = LocalDate.parse("2026-12-20")

    private fun memoryStore(): DataStore<Preferences> =
        object : DataStore<Preferences> {
            private val state = MutableStateFlow(emptyPreferences())

            override val data: Flow<Preferences> = state

            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
                val next = transform(state.value)
                state.value = next
                return next
            }
        }

    private val noSync =
        object : SyncScheduler {
            override fun schedule(interval: Duration) = Unit

            override fun cancel() = Unit
        }

    private val noReminder =
        object : ReminderScheduler {
            override fun scheduleDaily() = Unit

            override fun cancel() = Unit
        }

    private val noRetention =
        object : RetentionScheduler {
            override fun scheduleDaily() = Unit

            override fun cancel() = Unit
        }

    @Test
    fun `given hourly rows when steps are deleted then only the steps hours and the backfill flag go`() =
        runTest {
            val db =
                Room
                    .inMemoryDatabaseBuilder<HealthDatabase>()
                    .setDriver(AndroidSQLiteDriver())
                    .build()
            val settings = SettingsRepositoryImpl(memoryStore())
            val coordinator =
                SyncCoordinator(
                    runner =
                        SyncRunner { _, _ ->
                            SyncReport(SyncTrigger.MANUAL, Instant.EPOCH, Instant.EPOCH, emptyMap())
                        },
                    clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC),
                    throttleWindow = Duration.ofMinutes(5),
                    lastRunAtEpochMs = { null },
                )
            val wiper =
                DataWiper(
                    coordinator,
                    LazyDatabaseAccess(DatabaseOpener { db }),
                    settings,
                    noSync,
                    noReminder,
                    noRetention,
                    com.ruizurraca.healthmanager.core.testing.fakes
                        .FakeHistoryDepthStore(),
                    com.ruizurraca.healthmanager.core.testing.fakes
                        .FakeRecentReadStore(),
                )
            db.hourlyDao().upsertSteps(listOf(HourlyStepsEntity(1L, day, 0, 0, 100L, 1L)))
            db.hourlyDao().upsertCalories(listOf(HourlyCaloriesEntity(1L, day, 0, 0, 10.0, null, 1L)))
            settings.setHourlyBackfillDone(true)

            wiper.deleteLocalData(HealthDataType.STEPS)

            assertEquals(0, db.hourlyDao().countSteps())
            assertEquals(1, db.hourlyDao().countCalories())
            assertFalse(settings.hourlyBackfillDone())
            db.close()
        }
}
