package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.BuildConfig
import com.ruizurraca.healthmanager.ai.BuildConfigAiKeyProvider
import com.ruizurraca.healthmanager.core.ai.aiProviders
import com.ruizurraca.healthmanager.core.data.ai.AiConsentRepositoryImpl
import com.ruizurraca.healthmanager.core.domain.ai.AiConsentRepository
import com.ruizurraca.healthmanager.core.domain.ai.AiKeyProvider
import com.ruizurraca.healthmanager.core.domain.ai.AiProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AiModule {
    @Provides
    @Singleton
    fun consent(impl: AiConsentRepositoryImpl): AiConsentRepository = impl

    @Provides
    @Singleton
    fun aiKeys(): AiKeyProvider = BuildConfigAiKeyProvider(BuildConfig.GEMINI_API_KEY, BuildConfig.OPENAI_API_KEY)

    @Provides
    @Singleton
    fun providers(
        keys: AiKeyProvider,
        clock: Clock,
    ): List<@JvmSuppressWildcards AiProvider> = aiProviders(keys, clock)
}
