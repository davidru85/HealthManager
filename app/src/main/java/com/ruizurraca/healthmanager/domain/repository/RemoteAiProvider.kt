package com.ruizurraca.healthmanager.domain.repository

/**
 * An [AiAnalysisProvider] backed by a remote/cloud service.
 *
 * Currently bound to a mock implementation. When real providers are added, each one
 * implements this contract; a future user-facing selector can then resolve which
 * [RemoteAiProvider] to use (e.g. from a Hilt multibinding keyed by [AiAnalysisProvider.id]).
 */
interface RemoteAiProvider : AiAnalysisProvider
