package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.BuildConfig
import com.ruizurraca.healthmanager.data.ai.AiProviderConfig
import com.ruizurraca.healthmanager.data.ai.GeminiConfig
import com.ruizurraca.healthmanager.data.ai.OpenRouterConfig
import com.ruizurraca.healthmanager.data.ai.ChatGptConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    @Provides
    @Singleton
    fun provideHttpClient(json: Json): HttpClient = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(json)
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 60_000
            connectTimeoutMillis = 15_000
            socketTimeoutMillis = 60_000
        }
    }

    // Remote provider #1: Google Gemini (Google AI Studio). Key from GEMINI_API_KEY.
    // gemini-2.0-flash has free_tier limit:0 for this key's project (permanent 429, not a
    // daily reset); gemini-2.5-flash serves reliably (~0.7s) on the same v1beta endpoint.
    @Provides
    @Singleton
    @GeminiConfig
    fun provideGeminiConfig(): AiProviderConfig = AiProviderConfig(
        baseUrl = "https://generativelanguage.googleapis.com/v1beta/models",
        model = "gemini-2.5-flash",
        apiKey = BuildConfig.GEMINI_API_KEY
    )

    // Remote provider #2: OpenRouter (OpenAI-compatible). Key from OPENROUTER_API_KEY.
    // `model` is the primary; the provider also sends an OpenRouter `models` fallback list
    // (see OpenRouterRemoteAiAnalysisProvider.FALLBACK_MODELS) so a single throttled free
    // model doesn't fail the whole call. The previous default (qwen ...:free) was being
    // upstream rate-limited (HTTP 429); gemma-4-31b-it:free currently serves reliably and
    // fast. Swap the model id for any other OpenRouter model when needed.
    @Provides
    @Singleton
    @OpenRouterConfig
    fun provideOpenRouterConfig(): AiProviderConfig = AiProviderConfig(
        baseUrl = "https://openrouter.ai/api/v1/chat/completions",
        model = "google/gemma-4-31b-it:free",
        apiKey = BuildConfig.OPENROUTER_API_KEY
    )

    // Remote provider #3: ChatGPT (OpenAI). Key from CHATGPT_API_KEY.
    // Uses the standard OpenAI completions endpoint and gpt-4o-mini as the default model.
    @Provides
    @Singleton
    @ChatGptConfig
    fun provideChatGptConfig(): AiProviderConfig = AiProviderConfig(
        baseUrl = "https://api.openai.com/v1/chat/completions",
        model = "gpt-4o-mini",
        apiKey = BuildConfig.CHATGPT_API_KEY
    )
}
