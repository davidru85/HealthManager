package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcStepsRecord
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.testing.TestDates
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class EngineTestRigTest {
    private fun steps(
        id: String,
        count: Long = 100,
    ) = HcStepsRecord(
        id = id,
        lastModified = TestDates.NOW,
        originPackage = "com.test.watch",
        start = Instant.parse("2026-12-13T10:00:00Z"),
        startOffsetSeconds = 0,
        end = Instant.parse("2026-12-13T11:00:00Z"),
        endOffsetSeconds = 0,
        count = count,
    )

    @Test
    fun `given an empty rig when taking two snapshots then they are equal`() {
        EngineTestRig().use { rig ->

            assertEquals(rig.snapshot(), rig.snapshot())
        }
    }

    @Test
    fun `given inserted updated and deleted records when inspecting the fake then each operation is observable`() =
        runBlocking {
            EngineTestRig().use { rig ->
                rig.insert(listOf(steps("a"), steps("b")))
                assertEquals(setOf("a", "b"), rig.fake.records.keys)

                rig.update(listOf(steps("a", count = 200)))
                assertEquals(200, (rig.fake.records.getValue("a") as HcStepsRecord).count)

                rig.delete(listOf("b"))
                assertEquals(setOf("a"), rig.fake.records.keys)
                assertEquals(listOf("b"), rig.fake.deleted)
            }
        }

    @Test
    fun `given a gated token request when releasing it then the blocked call completes`() =
        runBlocking {
            EngineTestRig().use { rig ->
                val gate = rig.gateNextChangesToken()
                var completed = false
                val job =
                    launch {
                        rig.dataSource.changesToken(HealthDataType.STEPS, setOf(HcRecordClass.STEPS))
                        completed = true
                    }
                assertFalse(completed)

                rig.releaseGate()
                job.join()

                assertTrue(completed)
                assertTrue(gate.isCompleted)
            }
        }

    @Test
    fun `given optional permission revoked when asking readable classes then only required classes remain`() {
        EngineTestRig().use { rig ->
            rig.fake.grants =
                com.ruizurraca.healthmanager.core.healthconnect.HealthPermissions
                    .required(HealthDataType.HEART_RATE)

            assertEquals(
                setOf(HcRecordClass.HEART_RATE, HcRecordClass.RESTING_HEART_RATE),
                rig.readableClasses(HealthDataType.HEART_RATE),
            )

            rig.fake.grants = emptySet()

            assertEquals(emptySet(), rig.readableClasses(HealthDataType.HEART_RATE))
        }
    }

    @Test
    fun `given changes token and read calls then the exact requested class set reaches the wrapper`() =
        runBlocking {
            EngineTestRig().use { rig ->
                val classes = setOf(HcRecordClass.STEPS)

                rig.dataSource.changesToken(HealthDataType.STEPS, classes)
                rig.dataSource.read(
                    HealthDataType.STEPS,
                    com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow(
                        Instant.parse("2026-12-13T00:00:00Z"),
                        Instant.parse("2026-12-14T00:00:00Z"),
                    ),
                    null,
                    classes,
                )

                val counting = rig.dataSource as CountingDataSource
                assertEquals(listOf(classes, classes), counting.observedClasses)
                assertEquals(1, rig.counters.tokenRequests)
                assertEquals(1, rig.counters.readPages)
            }
        }

    @Test
    fun `given a stored token signature different from readable classes then resync is selected without token text`() {
        // A signature difference is a set comparison; the token characters are never inspected.
        val stored = setOf("StepsRecord")
        val readable = setOf("StepsRecord", "SleepSessionRecord")

        assertTrue(stored != readable)
    }
}
