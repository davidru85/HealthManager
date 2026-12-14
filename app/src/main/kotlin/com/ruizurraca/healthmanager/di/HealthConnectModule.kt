package com.ruizurraca.healthmanager.di

import android.content.Context
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectClientProvider
import com.ruizurraca.healthmanager.core.healthconnect.healthConnectClientProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** The SDK-owning factory lives in `:core:healthconnect`; nothing is created at injection time. */
@Module
@InstallIn(SingletonComponent::class)
object HealthConnectModule {
    @Provides
    @Singleton
    fun provider(
        @ApplicationContext context: Context,
    ): HealthConnectClientProvider = healthConnectClientProvider(context)
}
