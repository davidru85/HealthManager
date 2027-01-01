package com.ruizurraca.healthmanager.core.domain.ai

import com.ruizurraca.healthmanager.core.model.ai.AiBudget
import com.ruizurraca.healthmanager.core.model.ai.AiFailure
import com.ruizurraca.healthmanager.core.model.ai.AiLanguage
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

data class AiProviderStatus(
    val id: AiProviderId,
    val availability: AiAvailability,
    val needsConsent: Boolean,
)

/**
 * Chooses who writes a report (ADR-037) and keeps every cloud provider behind the consent of ADR-040.
 * In automatic mode the providers are tried in the order of [AiProviderId]; a picked one is tried alone.
 * A cancellation is never turned into a failure.
 */
class GenerateAiReportUseCase(
    providers: List<AiProvider>,
    private val build: BuildAiPayloadUseCase,
    private val consent: AiConsentRepository,
    private val guard: ReportLanguageGuard,
) {
    private val ordered = providers.sortedBy { it.id }

    suspend fun providers(): List<AiProviderStatus> =
        ordered.map { AiProviderStatus(it.id, it.availability(), it.id.needsConsent) }

    suspend fun hasData(scope: AiScope): Boolean = build(scope, AiBudget.FULL).hasData

    /** Fetches the on-device model. */
    fun download(): Flow<AiAvailability> = ordered.first { it.id == AiProviderId.ON_DEVICE }.download()

    suspend operator fun invoke(
        scope: AiScope,
        language: AiLanguage,
        picked: AiProviderId? = null,
    ): AiOutcome {
        val candidates = ordered.filter { picked == null || it.id == picked }
        val consented = consent.consent.first()?.version == AI_CONSENT_VERSION
        val allowed = candidates.filter { consented || !it.id.needsConsent }
        val usable = allowed.filter { it.availability() == AiAvailability.AVAILABLE }
        return if (usable.isEmpty()) {
            AiOutcome.Failure(unusable(candidates - allowed.toSet()))
        } else {
            firstReport(usable, scope, language)
        }
    }

    /** Consent is the reason only when a provider it removed could otherwise have answered. */
    private suspend fun unusable(withheld: List<AiProvider>): AiFailure =
        if (withheld.any { it.availability() == AiAvailability.AVAILABLE }) {
            AiFailure.ConsentMissing
        } else {
            AiFailure.NoProvider
        }

    private suspend fun firstReport(
        usable: List<AiProvider>,
        scope: AiScope,
        language: AiLanguage,
    ): AiOutcome {
        var outcome: AiOutcome = AiOutcome.Failure(AiFailure.NoData)
        for (provider in usable) {
            val payload = build(scope, provider.budget)
            if (!payload.hasData) return AiOutcome.Failure(AiFailure.NoData)
            outcome = inLanguage(provider.generate(payload, language), language)
            if (outcome is AiOutcome.Success) break
        }
        return withFullFacts(outcome, scope)
    }

    /** Whatever a provider says it wrote, a report in another language does not get through. */
    private suspend fun inLanguage(
        outcome: AiOutcome,
        language: AiLanguage,
    ): AiOutcome =
        if (outcome is AiOutcome.Success && !guard.accepts(outcome.report.content, language)) {
            AiOutcome.Failure(AiFailure.WrongLanguage)
        } else {
            outcome
        }

    /** The figures on screen do not depend on how much the chosen model could read. */
    private suspend fun withFullFacts(
        outcome: AiOutcome,
        scope: AiScope,
    ): AiOutcome =
        when (outcome) {
            is AiOutcome.Failure -> outcome
            is AiOutcome.Success -> AiOutcome.Success(outcome.report.copy(facts = build(scope, AiBudget.FULL)))
        }

    private val AiProviderId.needsConsent: Boolean
        get() = this != AiProviderId.ON_DEVICE
}
