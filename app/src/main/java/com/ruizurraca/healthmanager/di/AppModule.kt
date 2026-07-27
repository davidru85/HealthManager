package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.data.ai.AiCoreAnalysisProvider
import com.ruizurraca.healthmanager.data.ai.GeminiRemoteAiAnalysisProvider
import com.ruizurraca.healthmanager.data.ai.OpenRouterRemoteAiAnalysisProvider
import com.ruizurraca.healthmanager.data.ai.ChatGptRemoteAiAnalysisProvider
import com.ruizurraca.healthmanager.data.ai.RoutingAiAnalysisProvider
import com.ruizurraca.healthmanager.domain.repository.AiAnalysisProvider
import com.ruizurraca.healthmanager.domain.repository.LocalAiProvider
import com.ruizurraca.healthmanager.domain.repository.RemoteAiProvider
import com.ruizurraca.healthmanager.data.logging.CrashLogger
import com.ruizurraca.healthmanager.data.logging.LogcatDiagnosticsLogger
import com.ruizurraca.healthmanager.domain.repository.CrashReporter
import com.ruizurraca.healthmanager.domain.repository.DiagnosticsLogger
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    @Singleton
    abstract fun bindCrashReporter(
        impl: CrashLogger
    ): CrashReporter

    @Binds
    @Singleton
    abstract fun bindDiagnosticsLogger(
        impl: LogcatDiagnosticsLogger
    ): DiagnosticsLogger

    // On-device slot: AICore (Gemini Nano).
    @Binds
    @Singleton
    abstract fun bindLocalAiProvider(
        impl: AiCoreAnalysisProvider
    ): LocalAiProvider

    // Active provider injected into the use case: routes on-device first, then remote.
    @Binds
    @Singleton
    abstract fun bindAiAnalysisProvider(
        impl: RoutingAiAnalysisProvider
    ): AiAnalysisProvider

    companion object {
        /**
         * Remote providers in fallback order: [RoutingAiAnalysisProvider] tries each in
         * turn until one succeeds. Order is the priority:
         *   1. Google Gemini (free tier)
         *   2. ChatGPT (standard OpenAI API, reliable but typically paid)
         *   3. OpenRouter (OpenAI-compatible, free models available)
         */
        @Provides
        @Singleton
        fun provideRemoteAiProviders(
            gemini: GeminiRemoteAiAnalysisProvider,
            chatGpt: ChatGptRemoteAiAnalysisProvider,
            openRouter: OpenRouterRemoteAiAnalysisProvider
        ): List<RemoteAiProvider> = listOf(gemini, chatGpt, openRouter)
    }
}
