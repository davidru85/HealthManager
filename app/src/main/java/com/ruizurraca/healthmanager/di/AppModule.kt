package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.data.ai.AiCoreAnalysisProvider
import com.ruizurraca.healthmanager.data.ai.MockRemoteAiAnalysisProvider
import com.ruizurraca.healthmanager.data.ai.RoutingAiAnalysisProvider
import com.ruizurraca.healthmanager.domain.repository.AiAnalysisProvider
import com.ruizurraca.healthmanager.domain.repository.LocalAiProvider
import com.ruizurraca.healthmanager.domain.repository.RemoteAiProvider
import dagger.Binds
import dagger.Module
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

    // Remote slot: mock for now. Swap for a real RemoteAiProvider (e.g. an
    // HttpRemoteAiAnalysisProvider variant) once a vendor is chosen.
    @Binds
    @Singleton
    abstract fun bindRemoteAiProvider(
        impl: MockRemoteAiAnalysisProvider
    ): RemoteAiProvider

    // Active provider injected into the use case: routes on-device first, then remote.
    @Binds
    @Singleton
    abstract fun bindAiAnalysisProvider(
        impl: RoutingAiAnalysisProvider
    ): AiAnalysisProvider
}
