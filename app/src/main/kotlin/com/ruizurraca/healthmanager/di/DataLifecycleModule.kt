package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.domain.repository.DataLifecycleRepository
import com.ruizurraca.healthmanager.core.domain.usecase.WipeLocalDataUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * The data-lifecycle use cases. Its own module because `DomainModule` already sits at the function
 * threshold, and splitting by concern is better than raising a limit for one file.
 */
@Module
@InstallIn(SingletonComponent::class)
object DataLifecycleModule {
    @Provides
    @Singleton
    fun wipeLocalData(repository: DataLifecycleRepository): WipeLocalDataUseCase = WipeLocalDataUseCase(repository)
}
