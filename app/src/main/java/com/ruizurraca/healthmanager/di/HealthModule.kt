package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.data.repository.HealthRepositoryImpl
import com.ruizurraca.healthmanager.data.repository.SyncMetadataRepositoryImpl
import com.ruizurraca.healthmanager.domain.repository.HealthRepository
import com.ruizurraca.healthmanager.domain.repository.SyncMetadataRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class HealthModule {

    @Binds
    @Singleton
    abstract fun bindHealthRepository(
        impl: HealthRepositoryImpl
    ): HealthRepository

    @Binds
    @Singleton
    abstract fun bindSyncMetadataRepository(
        impl: SyncMetadataRepositoryImpl
    ): SyncMetadataRepository
}
