package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.ai.AiAvailability
import com.ruizurraca.healthmanager.core.domain.ai.AiOutcome
import com.ruizurraca.healthmanager.core.domain.ai.AiProvider
import com.ruizurraca.healthmanager.core.model.ai.AiBudget
import com.ruizurraca.healthmanager.core.model.ai.AiComparison
import com.ruizurraca.healthmanager.core.model.ai.AiFailure
import com.ruizurraca.healthmanager.core.model.ai.AiFinding
import com.ruizurraca.healthmanager.core.model.ai.AiLanguage
import com.ruizurraca.healthmanager.core.model.ai.AiPayload
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import com.ruizurraca.healthmanager.core.model.ai.AiReport
import com.ruizurraca.healthmanager.core.model.ai.AiReportContent
import com.ruizurraca.healthmanager.core.model.ai.AiTopic
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import java.time.Instant

/** Answers with a report unless [failure] or [thrown] is set, and records what it was asked. */
class FakeAiProvider(
    override val id: AiProviderId,
    override val budget: AiBudget = AiBudget.FULL,
) : AiProvider {
    var status = AiAvailability.AVAILABLE
    var failure: AiFailure? = null
    var thrown: Throwable? = null

    /** The language code it writes in, as [FakeLanguageDetector] reads it; null leaves the text unmarked. */
    var written: String? = null
    var downloads: List<AiAvailability> = emptyList()
    val payloads = mutableListOf<AiPayload>()

    override suspend fun availability(): AiAvailability = status

    override suspend fun generate(
        payload: AiPayload,
        language: AiLanguage,
    ): AiOutcome {
        payloads += payload
        thrown?.let { throw it }
        return failure?.let(AiOutcome::Failure)
            ?: AiOutcome.Success(AiReport(content(language), payload, id, "fake", Instant.EPOCH))
    }

    override fun download(): Flow<AiAvailability> = downloads.asFlow()

    private fun content(language: AiLanguage) =
        AiReportContent(
            headline = written?.let { "$it: " }.orEmpty() + "## ${language.englishName}",
            summary = "fake",
            assessment = "fake",
            wentWell = emptyList(),
            toImprove = emptyList(),
            findings = listOf(AiFinding(AiTopic.ROUTINE, "", "fake", AiComparison.UNKNOWN)),
            reference = null,
            missing = null,
        )
}
