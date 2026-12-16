package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.DataLifecycleRepository
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.domain.repository.WipeResult
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * The batch is per-type transactions, not one transaction: a failure half way leaves the earlier
 * types deleted and must not pretend otherwise. Order is `DATA_TYPE_ORDER`, so two runs with the
 * same set delete in the same sequence.
 */
class DeleteTypeDataUseCaseTest {
    private class RecordingRepository(
        private val failOn: HealthDataType? = null,
    ) : DataLifecycleRepository {
        val deleted = mutableListOf<HealthDataType>()

        override suspend fun wipeAllLocalData(): WipeResult = WipeResult.SUCCESS

        override suspend fun deleteLocalData(type: HealthDataType) {
            if (type == failOn) error("delete failed for $type")
            deleted += type
        }
    }

    private fun settings(): SettingsRepository = FakeSettingsRepository()

    @Test
    fun `given a set then it deletes in DATA_TYPE_ORDER regardless of set iteration`() =
        runTest {
            val repository = RecordingRepository()
            val useCase = DeleteTypeDataUseCase(repository, settings())

            useCase(setOf(HealthDataType.HEART_RATE, HealthDataType.STEPS, HealthDataType.SLEEP))

            // STEPS before SLEEP before HEART_RATE, exactly as DATA_TYPE_ORDER lists them.
            assertEquals(
                listOf(HealthDataType.STEPS, HealthDataType.SLEEP, HealthDataType.HEART_RATE),
                repository.deleted,
            )
        }

    @Test
    fun `given an empty set then nothing is deleted`() =
        runTest {
            val repository = RecordingRepository()

            DeleteTypeDataUseCase(repository, settings())(emptySet())

            assertEquals(emptyList(), repository.deleted)
        }

    @Test
    fun `given a successful delete then that type's prompt is cleared`() =
        runTest {
            val repository = RecordingRepository()
            val settings = FakeSettingsRepository()
            settings.addPendingRevocationPrompt(HealthDataType.STEPS)

            DeleteTypeDataUseCase(repository, settings)(setOf(HealthDataType.STEPS))

            assertEquals(
                emptySet(),
                settings.settings.let { it.first().pendingRevocationPrompts },
            )
        }

    @Test
    fun `given a failure then the batch stops and later types keep their prompts`() =
        runTest {
            val repository = RecordingRepository(failOn = HealthDataType.STEPS)
            val settings = FakeSettingsRepository()
            settings.addPendingRevocationPrompt(HealthDataType.STEPS)
            settings.addPendingRevocationPrompt(HealthDataType.SLEEP)

            var failure: Throwable? = null
            try {
                DeleteTypeDataUseCase(repository, settings)(setOf(HealthDataType.STEPS, HealthDataType.SLEEP))
            } catch (error: IllegalStateException) {
                failure = error
            }

            assertIs<IllegalStateException>(failure)
            // STEPS failed first, so SLEEP was never attempted and its prompt survives for a retry.
            assertEquals(emptyList(), repository.deleted)
            val pending = settings.settings.first().pendingRevocationPrompts
            assertEquals(setOf(HealthDataType.STEPS, HealthDataType.SLEEP), pending)
        }

    @Test
    fun `given a later type fails then the earlier deletions stay and only their prompts clear`() =
        runTest {
            val repository = RecordingRepository(failOn = HealthDataType.SLEEP)
            val settings = FakeSettingsRepository()
            settings.addPendingRevocationPrompt(HealthDataType.STEPS)
            settings.addPendingRevocationPrompt(HealthDataType.SLEEP)

            var failure: Throwable? = null
            try {
                DeleteTypeDataUseCase(repository, settings)(setOf(HealthDataType.STEPS, HealthDataType.SLEEP))
            } catch (error: IllegalStateException) {
                failure = error
            }

            assertIs<IllegalStateException>(failure)
            assertEquals(listOf(HealthDataType.STEPS), repository.deleted)
            assertEquals(
                setOf(HealthDataType.SLEEP),
                settings.settings.first().pendingRevocationPrompts,
            )
        }
}
