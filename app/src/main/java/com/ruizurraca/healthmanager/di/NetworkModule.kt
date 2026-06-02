package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.BuildConfig
import com.ruizurraca.healthmanager.data.ai.AiProviderConfig
import com.ruizurraca.healthmanager.data.ai.GeminiConfig
import com.ruizurraca.healthmanager.data.ai.OpenRouterConfig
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
    @Provides
    @Singleton
    @GeminiConfig
    fun provideGeminiConfig(): AiProviderConfig = AiProviderConfig(
        baseUrl = "https://generativelanguage.googleapis.com/v1beta/models",
        model = "gemini-2.0-flash",
        apiKey = BuildConfig.GEMINI_API_KEY
    )

    // Remote provider #2: OpenRouter (OpenAI-compatible). Key from OPENROUTER_API_KEY.
    // Model chosen for speed: a Mixture-of-Experts model with only ~3B active params
    // (the "a3b"), so it generates faster than the dense free alternatives. Swap the
    // model id for any other OpenRouter model when needed.
    @Provides
    @Singleton
    @OpenRouterConfig
    fun provideOpenRouterConfig(): AiProviderConfig = AiProviderConfig(
        baseUrl = "https://openrouter.ai/api/v1/chat/completions",
        model = "qwen/qwen3-next-80b-a3b-instruct:free",
        apiKey = BuildConfig.OPENROUTER_API_KEY
    )
}
