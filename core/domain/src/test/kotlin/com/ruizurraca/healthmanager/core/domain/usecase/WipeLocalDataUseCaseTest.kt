package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.DataLifecycleRepository
import com.ruizurraca.healthmanager.core.domain.repository.WipeResult
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The use case is a pass-through on purpose: the contract is the enum, not a richer result. */
class WipeLocalDataUseCaseTest {
    private class Fake(
        private val result: WipeResult,
    ) : DataLifecycleRepository {
        var calls = 0

        override suspend fun wipeAllLocalData(): WipeResult {
            calls++
            return result
        }

        override suspend fun deleteLocalData(type: HealthDataType) = Unit
    }

    @Test
    fun `given a successful wipe then SUCCESS is returned unchanged`() =
        runTest {
            val fake = Fake(WipeResult.SUCCESS)

            assertEquals(WipeResult.SUCCESS, WipeLocalDataUseCase(fake)())
            assertEquals(1, fake.calls)
        }

    @Test
    fun `given a failed wipe then FAILURE is returned unchanged`() =
        runTest {
            assertEquals(WipeResult.FAILURE, WipeLocalDataUseCase(Fake(WipeResult.FAILURE))())
        }
}
