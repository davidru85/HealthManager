package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.data.repository.HistoryRepositoryImpl
import com.ruizurraca.healthmanager.core.domain.repository.HistoryRepository
import com.ruizurraca.healthmanager.core.domain.usecase.RequestFullHistoryUseCase
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class HistoryBindsModule {
    @Binds
    abstract fun historyRepository(impl: HistoryRepositoryImpl): HistoryRepository
}

@Module
@InstallIn(SingletonComponent::class)
object HistoryModule {
    @Provides
    fun requestFullHistory(history: HistoryRepository): RequestFullHistoryUseCase = RequestFullHistoryUseCase(history)
}
