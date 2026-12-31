package com.ruizurraca.healthmanager.core.ai.local

import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.GenerateContentRequest
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.TextPart
import com.ruizurraca.healthmanager.core.domain.ai.AiAvailability
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val TEMPERATURE = 0.2f

internal fun availabilityOf(featureStatus: Int): AiAvailability =
    when (featureStatus) {
        FeatureStatus.AVAILABLE -> AiAvailability.AVAILABLE
        FeatureStatus.DOWNLOADABLE -> AiAvailability.DOWNLOADABLE
        FeatureStatus.DOWNLOADING -> AiAvailability.DOWNLOADING
        else -> AiAvailability.UNAVAILABLE
    }

internal fun onDeviceRequest(prompt: String): GenerateContentRequest =
    GenerateContentRequest
        .Builder(TextPart(prompt))
        .apply {
            temperature = TEMPERATURE
            maxOutputTokens = MAX_OUTPUT_TOKENS
        }.build()

/** Gemini Nano through the ML Kit Prompt API. The client is created on first use. */
internal class MlKitOnDeviceModel : OnDeviceModel {
    private val client by lazy { Generation.getClient() }

    override suspend fun status(): AiAvailability = availabilityOf(client.checkStatus())

    override fun download(): Flow<AiAvailability> =
        client.download().map { status ->
            when (status) {
                is DownloadStatus.DownloadCompleted -> AiAvailability.AVAILABLE
                // A failed download can be tried again with another tap.
                is DownloadStatus.DownloadFailed -> AiAvailability.DOWNLOADABLE
                else -> AiAvailability.DOWNLOADING
            }
        }

    override suspend fun tokenLimit(): Int = client.getTokenLimit()

    override suspend fun countTokens(prompt: String): Int = client.countTokens(onDeviceRequest(prompt)).totalTokens

    override suspend fun generate(prompt: String): String =
        client
            .generateContent(onDeviceRequest(prompt))
            .candidates
            .firstOrNull()
            ?.text
            .orEmpty()
}
