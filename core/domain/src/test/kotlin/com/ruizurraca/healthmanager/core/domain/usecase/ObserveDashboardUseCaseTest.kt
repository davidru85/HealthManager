package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.PermissionState
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHealthAccessRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import kotlinx.coroutines.test.runTest
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

class ObserveDashboardUseCaseTest {
    private val clock = FakeClock(Instant.parse("2026-12-15T12:00:00Z"))
    private val sync = FakeSyncRepository()
    private val access = FakeHealthAccessRepository()
    private val useCase = ObserveDashboardUseCase(ObserveTodayUseCase(clock) { ZoneId.of("UTC") }, sync, access)

    private fun permission(
        background: Boolean,
        feature: Boolean,
    ) = PermissionState(
        grantedTypes = emptySet(),
        backgroundGranted = background,
        historyGranted = false,
        backgroundFeatureAvailable = feature,
        historyFeatureAvailable = true,
    )

    @Test
    fun `given background permission and feature then degraded mode is none`() =
        runTest {
            access.setPermissionState(permission(background = true, feature = true))

            useCase().test {
                assertEquals(DegradedMode.NONE, awaitItem().degradedMode)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given background permission missing then degraded mode names it`() =
        runTest {
            access.setPermissionState(permission(background = false, feature = true))

            useCase().test {
                assertEquals(DegradedMode.BACKGROUND_PERMISSION_MISSING, awaitItem().degradedMode)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given background feature unavailable then degraded mode names it`() =
        runTest {
            access.setPermissionState(permission(background = false, feature = false))

            useCase().test {
                assertEquals(DegradedMode.BACKGROUND_UNAVAILABLE, awaitItem().degradedMode)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given sync status failed then state reflects it and keeps the last success`() =
        runTest {
            val last = Instant.parse("2026-12-15T10:00:00Z")
            sync.status.value = SyncStatus.Failed(last, SyncFailure.Transient)

            useCase().test {
                val state = awaitItem()

                assertEquals(last, state.lastSuccessAt)
                assertEquals(SyncStatus.Failed(last, SyncFailure.Transient), state.syncStatus)
                assertEquals(TestDatesDay.FIFTEENTH, state.today.toString())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given type states with successes and status Idle null then lastSuccessAt is the newest type success`() =
        runTest {
            val older = Instant.parse("2026-12-15T08:00:00Z")
            val newest = Instant.parse("2026-12-15T11:00:00Z")
            sync.typeStates.value =
                mapOf(
                    HealthDataType.STEPS to
                        typeState(HealthDataType.STEPS, older),
                    HealthDataType.SLEEP to
                        typeState(HealthDataType.SLEEP, newest),
                )
            sync.status.value = SyncStatus.Idle(lastSuccessAt = null)

            useCase().test {
                // A fresh process has no in-memory success; the persisted rows are the truth.
                assertEquals(newest, awaitItem().lastSuccessAt)
                cancelAndIgnoreRemainingEvents()
            }
        }

    private fun typeState(
        type: HealthDataType,
        at: Instant,
    ) = TypeSyncState(
        type = type,
        phase = TypePhase.UP_TO_DATE,
        lastSuccessAt = at,
        lastError = null,
        importProgress = null,
    )

    @Test
    fun `given permission state changes then degraded mode updates`() =
        runTest {
            access.setPermissionState(permission(background = true, feature = true))

            useCase().test {
                awaitItem()
                access.setPermissionState(permission(background = false, feature = true))
                assertEquals(DegradedMode.BACKGROUND_PERMISSION_MISSING, awaitItem().degradedMode)
                cancelAndIgnoreRemainingEvents()
            }
        }

    private object TestDatesDay {
        const val FIFTEENTH = "2026-12-15"
    }
}
