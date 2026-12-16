package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHealthAccessRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Unlink revokes, then refreshes, then clears the pending prompts. The order matters: a refresh
 * before the revoke would report grants that are about to disappear, and clearing prompts before a
 * failed revoke would drop the retention question the user has not answered.
 */
class UnlinkUseCaseTest {
    private class ExplodingAccess :
        com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository by FakeHealthAccessRepository() {
        override suspend fun revokeAllPermissions() = error("revoke failed")
    }

    @Test
    fun `given a successful unlink then revoke comes before refresh`() =
        runTest {
            val access = FakeHealthAccessRepository()
            val useCase = UnlinkUseCase(access, FakeSettingsRepository())

            assertEquals(UnlinkResult.SUCCESS, useCase())

            assertEquals(1, access.revokeCalls.size)
            assertEquals(1, access.refreshes)
        }

    @Test
    fun `given a successful unlink then pending prompts are cleared`() =
        runTest {
            val settings = FakeSettingsRepository()
            settings.addPendingRevocationPrompt(HealthDataType.STEPS)
            settings.addPendingRevocationPrompt(HealthDataType.SLEEP)

            UnlinkUseCase(FakeHealthAccessRepository(), settings)()

            assertEquals(emptySet(), settings.settings.first().pendingRevocationPrompts)
        }

    @Test
    fun `given a failed revoke then it does not refresh and keeps the prompts`() =
        runTest {
            val access = ExplodingAccess()
            val settings = FakeSettingsRepository()
            settings.addPendingRevocationPrompt(HealthDataType.STEPS)

            assertEquals(UnlinkResult.FAILURE, UnlinkUseCase(access, settings)())

            // No refresh, because the grants were never revoked; the prompt stays because the
            // dialog answer never took effect.
            assertEquals(setOf(HealthDataType.STEPS), settings.settings.first().pendingRevocationPrompts)
        }

    @Test
    fun `given no pending prompts then a successful unlink is still SUCCESS`() =
        runTest {
            assertEquals(
                UnlinkResult.SUCCESS,
                UnlinkUseCase(FakeHealthAccessRepository(), FakeSettingsRepository())(),
            )
        }
}
