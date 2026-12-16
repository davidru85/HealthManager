package com.ruizurraca.healthmanager.di

import android.content.Context
import com.ruizurraca.healthmanager.core.data.label.AppLabelResolver
import com.ruizurraca.healthmanager.core.data.label.DefaultAppLabelResolver
import com.ruizurraca.healthmanager.core.data.label.PackageManagerAppInfoLookup
import com.ruizurraca.healthmanager.core.domain.repository.AppLabelRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

/**
 * App labels for source rows. No `QUERY_ALL_PACKAGES` is declared: an origin the app cannot see
 * falls back to its package name, which is visible and unambiguous.
 */
@Module
@InstallIn(SingletonComponent::class)
object LabelModule {
    @Provides
    fun labelRepository(
        @ApplicationContext context: Context,
    ): AppLabelRepository = DefaultAppLabelResolver(PackageManagerAppInfoLookup(context.packageManager))
}
