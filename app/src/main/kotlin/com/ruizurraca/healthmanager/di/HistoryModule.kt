package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.data.repository.HistoryRepositoryImpl
import com.ruizurraca.healthmanager.core.domain.repository.HistoryRepository
import com.ruizurraca.healthmanager.core.domain.usecase.HistoryAccessResultUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.LoadOlderHistoryUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveLoadOlderUseCase
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** ADR-032: the repository that grows a list's depth, and the three use cases the screens call. */
@Module
@InstallIn(SingletonComponent::class)
object HistoryModule {
    @Provides
    fun observeLoadOlder(repository: HistoryRepository): ObserveLoadOlderUseCase = ObserveLoadOlderUseCase(repository)

    @Provides
    fun loadOlderHistory(repository: HistoryRepository): LoadOlderHistoryUseCase = LoadOlderHistoryUseCase(repository)

    @Provides
    fun historyAccessResult(repository: HistoryRepository): HistoryAccessResultUseCase =
        HistoryAccessResultUseCase(repository)

    @Module
    @InstallIn(SingletonComponent::class)
    interface Bindings {
        @Binds
        @Singleton
        fun historyRepository(impl: HistoryRepositoryImpl): HistoryRepository
    }
}
