package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.data.sync.calories.CaloriesSyncer
import com.ruizurraca.healthmanager.core.data.sync.exercise.ExerciseSyncer
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateSyncer
import com.ruizurraca.healthmanager.core.data.sync.sleep.SleepSyncer
import com.ruizurraca.healthmanager.core.data.sync.steps.StepsSyncer
import com.ruizurraca.healthmanager.core.data.sync.weight.WeightSyncer
import com.ruizurraca.healthmanager.core.database.model.ApplyResult
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.testing.TestDates
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Duration
import kotlin.test.assertEquals

/**
 * ADR-030: each 7-day block is aggregated or resolved before the next one is read, so the list and
 * the dashboard fill block by block instead of at the end of the whole range.
 */
@RunWith(RobolectricTestRunner::class)
class ImportDrainPerBlockTest {
    private fun events() = mutableListOf<String>()

    @Test
    fun `given two steps blocks then the first is drained before the second is applied`() =
        runTest {
            EngineTestRig().use { rig ->
                val events = events()
                val syncer =
                    StepsSyncer(
                        dataSource = rig.dataSource,
                        store = SyncStateStore(rig.databaseAccess),
                        applyPage = { _, cursor ->
                            events += "apply"
                            ApplyResult(1, 0, 0, setOf(TestDates.day(cursor?.completedBlocks ?: 1)))
                        },
                        drainDays = { days ->
                            events += "drain"
                            days.size
                        },
                        mapper = SyncExceptionMapper(SyncLogger { }),
                        clock = rig.clock,
                        historyRange = { Duration.ofDays(14) },
                        historyGranted = { true },
                    )

                syncer.sync("manual")

                assertEquals(listOf("apply", "drain", "apply", "drain"), events)
            }
        }

    @Test
    fun `given two calories blocks then the first is drained before the second is applied`() =
        runTest {
            EngineTestRig().use { rig ->
                val events = events()
                val syncer =
                    CaloriesSyncer(
                        dataSource = rig.dataSource,
                        store = SyncStateStore(rig.databaseAccess),
                        applyPage = { _, cursor ->
                            events += "apply"
                            ApplyResult(1, 0, 0, setOf(TestDates.day(cursor?.completedBlocks ?: 1)))
                        },
                        drainDays = { days ->
                            events += "drain"
                            days.size
                        },
                        mapper = SyncExceptionMapper(SyncLogger { }),
                        clock = rig.clock,
                        historyRange = { Duration.ofDays(14) },
                        historyGranted = { true },
                    )

                syncer.sync("manual")

                assertEquals(listOf("apply", "drain", "apply", "drain"), events)
            }
        }

    @Test
    fun `given two weight blocks then the first is resolved before the second is applied`() =
        runTest {
            EngineTestRig().use { rig ->
                val events = events()
                val syncer =
                    WeightSyncer(
                        dataSource = rig.dataSource,
                        store = SyncStateStore(rig.databaseAccess),
                        applyPage = { _, _ ->
                            events += "apply"
                            ApplyResult(1, 0, 0, setOf(TestDates.day(1)))
                        },
                        resolveDuplicates = { events += "drain" },
                        mapper = SyncExceptionMapper(SyncLogger { }),
                        clock = rig.clock,
                        historyRange = { Duration.ofDays(14) },
                        historyGranted = { true },
                    )

                syncer.sync("manual")

                assertEquals(listOf("apply", "drain", "apply", "drain"), events)
            }
        }

    @Test
    fun `given two sleep blocks then the first is resolved before the second is applied`() =
        runTest {
            EngineTestRig().use { rig ->
                val events = events()
                val syncer =
                    SleepSyncer(
                        dataSource = rig.dataSource,
                        store = SyncStateStore(rig.databaseAccess),
                        applyPage = { _, _ ->
                            events += "apply"
                            ApplyResult(1, 0, 0, setOf(TestDates.day(1)))
                        },
                        resolveDuplicates = { events += "drain" },
                        mapper = SyncExceptionMapper(SyncLogger { }),
                        clock = rig.clock,
                        historyRange = { Duration.ofDays(14) },
                        historyGranted = { true },
                    )

                syncer.sync("manual")

                assertEquals(listOf("apply", "drain", "apply", "drain"), events)
            }
        }

    @Test
    fun `given two exercise blocks then the first is resolved before the second is applied`() =
        runTest {
            EngineTestRig().use { rig ->
                val events = events()
                val syncer =
                    ExerciseSyncer(
                        dataSource = rig.dataSource,
                        store = SyncStateStore(rig.databaseAccess),
                        applyPage = { _, _ ->
                            events += "apply"
                            ApplyResult(1, 0, 0, setOf(TestDates.day(1)))
                        },
                        resolveDuplicates = { events += "drain" },
                        mapper = SyncExceptionMapper(SyncLogger { }),
                        clock = rig.clock,
                        historyRange = { Duration.ofDays(14) },
                        historyGranted = { true },
                    )

                syncer.sync("manual")

                assertEquals(listOf("apply", "drain", "apply", "drain"), events)
            }
        }

    @Test
    fun `given two heart rate blocks then the first is resolved before the second is applied`() =
        runTest {
            EngineTestRig().use { rig ->
                val events = events()
                var day = 1
                val syncer =
                    HeartRateSyncer(
                        dataSource = rig.dataSource,
                        store = SyncStateStore(rig.databaseAccess),
                        applySamples = { _ ->
                            events += "apply"
                            ApplyResult(1, 0, 0, setOf(TestDates.day(day++)))
                        },
                        resolveDays = { events += "drain" },
                        mapper = SyncExceptionMapper(SyncLogger { }),
                        clock = rig.clock,
                        historyRange = { Duration.ofDays(14) },
                        historyGranted = { true },
                        grantedPermissions = {
                            setOf(HealthDataType.HEART_RATE.let { "android.permission.health.READ_HEART_RATE" })
                        },
                    )

                syncer.sync("manual")

                assertEquals(listOf("apply", "drain", "apply", "drain"), events)
            }
        }
}
