package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.data.ai.AiProviderConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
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
        // TODO(provider): configure request timeouts / logging when wiring a real provider.
    }

    @Provides
    @Singleton
    fun provideAiProviderConfig(): AiProviderConfig = AiProviderConfig(
        // TODO(provider): set the chosen provider endpoint, model id and api key.
        // Keep the key out of VCS (e.g. local.properties -> BuildConfig) once defined.
        baseUrl = "",
        model = "",
        apiKey = ""
    )
}
