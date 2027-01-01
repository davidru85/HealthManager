package com.ruizurraca.healthmanager.core.ai

import com.ruizurraca.healthmanager.core.ai.cloud.GeminiProvider
import com.ruizurraca.healthmanager.core.ai.cloud.OpenAiProvider
import com.ruizurraca.healthmanager.core.ai.cloud.OpenRouterProvider
import com.ruizurraca.healthmanager.core.ai.cloud.aiHttpClient
import com.ruizurraca.healthmanager.core.ai.local.OnDeviceProvider
import com.ruizurraca.healthmanager.core.domain.ai.AiKeyProvider
import com.ruizurraca.healthmanager.core.domain.ai.AiProvider
import com.ruizurraca.healthmanager.core.domain.ai.ReportLanguageGuard
import io.ktor.client.engine.okhttp.OkHttp
import java.time.Clock

/** Every provider the app wires, in the order of Automatic mode. The HTTP library stays inside this module. */
fun aiProviders(
    keys: AiKeyProvider,
    clock: Clock,
    guard: ReportLanguageGuard,
): List<AiProvider> {
    val client = aiHttpClient(OkHttp.create())
    return listOf(
        OnDeviceProvider(clock, guard),
        GeminiProvider(client, keys, clock),
        OpenAiProvider(client, keys, clock),
        OpenRouterProvider(client, keys, clock),
    )
}
