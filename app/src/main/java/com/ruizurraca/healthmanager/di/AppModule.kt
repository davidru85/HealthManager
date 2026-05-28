package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.data.repository.DummyAiAnalysisRepositoryImpl
import com.ruizurraca.healthmanager.domain.repository.AiAnalysisProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    @Singleton
    abstract fun bindAiAnalysisProvider(
        impl: DummyAiAnalysisRepositoryImpl
    ): AiAnalysisProvider
}
