package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.PrivacyPolicyLinkImpl
import com.ruizurraca.healthmanager.core.domain.PrivacyPolicyLink
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** The policy URL, injected rather than instantiated in each route (U-07). */
@Module
@InstallIn(SingletonComponent::class)
object PrivacyModule {
    @Provides
    @Singleton
    fun privacyPolicyLink(): PrivacyPolicyLink = PrivacyPolicyLinkImpl()
}
