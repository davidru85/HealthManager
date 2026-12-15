package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository

/**
 * Marks onboarding as finished. Deliberately the smallest possible use case: it does not request a
 * sync, navigate, or own a scope. Those belong to the app layer, so the domain stays free of Android
 * and the use case stays trivially testable.
 */
class CompleteOnboardingUseCase(
    private val settings: SettingsRepository,
) {
    suspend operator fun invoke() = settings.setOnboardingCompleted(true)
}
