package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.data.ai.AiCoreAnalysisProvider
import com.ruizurraca.healthmanager.data.ai.GeminiRemoteAiAnalysisProvider
import com.ruizurraca.healthmanager.data.ai.OpenRouterRemoteAiAnalysisProvider
import com.ruizurraca.healthmanager.data.ai.RoutingAiAnalysisProvider
import com.ruizurraca.healthmanager.domain.repository.AiAnalysisProvider
import com.ruizurraca.healthmanager.domain.repository.LocalAiProvider
import com.ruizurraca.healthmanager.domain.repository.RemoteAiProvider
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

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
         *   2. OpenRouter (OpenAI-compatible, free models available)
         *   3. (undecided) — append here when chosen; the router is unaffected.
         */
        @Provides
        @Singleton
        fun provideRemoteAiProviders(
            gemini: GeminiRemoteAiAnalysisProvider,
            openRouter: OpenRouterRemoteAiAnalysisProvider
        ): List<RemoteAiProvider> = listOf(gemini, openRouter)
    }
}
