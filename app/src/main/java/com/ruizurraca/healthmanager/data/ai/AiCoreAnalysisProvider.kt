package com.ruizurraca.healthmanager.data.ai

import android.content.Context
import com.google.ai.edge.aicore.GenerativeModel
import com.google.ai.edge.aicore.generationConfig
import com.ruizurraca.healthmanager.domain.model.AiAnalysisRequest
import com.ruizurraca.healthmanager.domain.model.AiAnalysisResponse
import com.ruizurraca.healthmanager.domain.repository.AiChoice
import com.ruizurraca.healthmanager.domain.repository.LocalAiProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * On-device [AiAnalysisProvider] backed by Google AICore (Gemini Nano).
 *
 * On-device inference is only available on a small set of devices, so [isAvailable]
 * acts as a lightweight gate for the routing layer. Any runtime failure during
 * generation is propagated so the caller can fall back to a remote provider.
 */
@Singleton
class AiCoreAnalysisProvider @Inject constructor(
    @ApplicationContext private val context: Context,
    private val promptBuilder: HealthAnalysisPromptBuilder
) : LocalAiProvider {

    override val id: String = "aicore_local_provider"
    override val displayName: String = "On-device AICore (Gemini Nano)"

    /**
     * Quick check for whether on-device inference can be attempted: the AICore
     * system service must be present on the device. Actual model readiness is
     * resolved lazily in [analyzeHealthData] via [GenerativeModel.prepareInferenceEngine].
     */
    override suspend fun isAvailable(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            context.packageManager.getPackageInfo(AICORE_SYSTEM_PACKAGE, 0)
            true
        }.getOrDefault(false)
    }

    override suspend fun analyzeHealthData(
        request: AiAnalysisRequest,
        aiChoice: AiChoice?
    ): AiAnalysisResponse {
        val model = GenerativeModel(
            generationConfig = generationConfig {
                context = this@AiCoreAnalysisProvider.context
                temperature = TEMPERATURE
                topK = TOP_K
                maxOutputTokens = MAX_OUTPUT_TOKENS
            }
        )

        return try {
            model.prepareInferenceEngine()
            val prompt = promptBuilder.build(request)
            val markdown = model.generateContent(prompt).text.orEmpty()
            AiAnalysisResponse(
                reportId = UUID.randomUUID().toString(),
                timestampIso = Instant.now().toString(),
                markdownReport = markdown
            )
        } finally {
            model.close()
        }
    }

    private companion object {
        const val AICORE_SYSTEM_PACKAGE = "com.google.android.aicore"
        const val TEMPERATURE = 0.2f
        const val TOP_K = 16
        const val MAX_OUTPUT_TOKENS = 1024
    }
}
