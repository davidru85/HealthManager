package com.ruizurraca.healthmanager.data.ai

import javax.inject.Qualifier

/**
 * Qualifiers that distinguish the per-vendor [AiProviderConfig] instances, so each remote
 * provider receives its own endpoint/model/key. Add a new qualifier here when a third
 * remote vendor is introduced.
 */

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class GeminiConfig

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class OpenRouterConfig

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ChatGptConfig
