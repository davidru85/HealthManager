package com.ruizurraca.healthmanager.core.domain.usecase

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.model.DailySteps
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import com.ruizurraca.healthmanager.core.testing.TestDates
import com.ruizurraca.healthmanager.core.testing.fakes.FakeStepsRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSyncRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SimpleUseCasesTest {
    @Test
    fun `given a sync status when observing then the status flow is passed through`() =
        runTest {
            val repository = FakeSyncRepository()
            repository.status.value = SyncStatus.Idle(TestDates.NOW)

            ObserveSyncStatusUseCase(repository)().test {
                assertEquals(SyncStatus.Idle(TestDates.NOW), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `given a manual trigger when requesting a sync then the repository records it`() =
        runTest {
            val repository = FakeSyncRepository()

            RequestSyncUseCase(repository)(SyncTrigger.MANUAL)

            assertEquals(listOf(SyncTrigger.MANUAL), repository.syncCalls)
        }

    @Test
    fun `given a day range when observing daily steps then rows pass through`() =
        runTest {
            val repository = FakeStepsRepository()
            val steps = DailySteps(TestDates.day(13), total = 1200, computedAt = TestDates.NOW)
            repository.data.value = listOf(steps)

            ObserveDailyStepsUseCase(repository)(TestDates.day(13)..TestDates.day(15)).test {
                assertEquals(listOf(steps), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }
}
