package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.domain.repository.DataLifecycleRepository
import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.domain.usecase.DeleteTypeDataUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveRevocationPromptUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.UnlinkUseCase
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

    @Provides
    @Singleton
    fun unlink(
        healthAccess: HealthAccessRepository,
        settings: SettingsRepository,
    ): UnlinkUseCase = UnlinkUseCase(healthAccess, settings)

    @Provides
    @Singleton
    fun deleteTypeData(
        repository: DataLifecycleRepository,
        settings: SettingsRepository,
    ): DeleteTypeDataUseCase = DeleteTypeDataUseCase(repository, settings)

    @Provides
    @Singleton
    fun observeRevocation(settings: SettingsRepository): ObserveRevocationPromptUseCase =
        ObserveRevocationPromptUseCase(settings)

    @Provides
    @Singleton
    fun dataLifecycleCollaborators(
        wipe: WipeLocalDataUseCase,
        unlink: UnlinkUseCase,
        deleteTypes: DeleteTypeDataUseCase,
        observeRevocation: ObserveRevocationPromptUseCase,
    ): com.ruizurraca.healthmanager.feature.settings.DataLifecycleCollaborators =
        com.ruizurraca.healthmanager.feature.settings.DataLifecycleCollaborators(
            wipe = wipe,
            unlink = unlink,
            deleteTypes = deleteTypes,
            observeRevocation = observeRevocation,
        )
}
