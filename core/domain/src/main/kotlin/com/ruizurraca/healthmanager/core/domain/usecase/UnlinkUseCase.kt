package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.first

/** What an unlink ended as. `FAILURE` means the grants may still be there; the UI must not claim otherwise. */
enum class UnlinkResult { SUCCESS, FAILURE }

/**
 * Unlinking is the reverse of onboarding: revoke the grants, then re-read the state so the cards
 * show their permission-missing face.
 *
 * It deliberately does **not** delete anything. The dialog already told the user that saved data is
 * kept, so removing it here would contradict the sentence they just accepted; deletion is a separate,
 * explicit action. Pending prompts are cleared only after a revoke that actually succeeded.
 */
class UnlinkUseCase(
    private val healthAccess: HealthAccessRepository,
    private val settings: SettingsRepository,
) {
    suspend operator fun invoke(): UnlinkResult {
        // `runCatching` keeps the throwable instead of dropping it, and `CancellationException` is
        // rethrown so a cancelled unlink is not reported as a failure.
        val outcome = runCatching { perform() }
        val failure = outcome.exceptionOrNull()
        if (failure is kotlinx.coroutines.CancellationException) throw failure
        return if (outcome.isSuccess) UnlinkResult.SUCCESS else UnlinkResult.FAILURE
    }

    private suspend fun perform() {
        healthAccess.revokeAllPermissions()
        // After the revoke, not before: a refresh that ran first would report grants that are about
        // to be gone.
        healthAccess.refreshPermissionState()
        // The in-app dialog already answered the retention question for every type.
        settings.settings.first().pendingRevocationPrompts.forEach { type ->
            settings.clearPendingRevocationPrompt(type)
        }
    }
}
