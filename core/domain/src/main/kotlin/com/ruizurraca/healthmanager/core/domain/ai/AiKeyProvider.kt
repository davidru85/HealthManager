package com.ruizurraca.healthmanager.core.domain.ai

import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
import kotlinx.coroutines.flow.Flow

/** The API key of a cloud provider, or null when none is configured. */
fun interface AiKeyProvider {
    /** Suspending because the key may be encrypted on disk; the callers are already suspend. */
    suspend fun key(provider: AiProviderId): String?
}

/**
 * The keys the reader typed into Settings, one per cloud provider (ADR-038 step 2). A key never leaves this
 * device, is never shown back in full, and deleting it makes the provider unavailable, not broken.
 */
interface AiKeyStore {
    /** What Settings shows: for each provider, whether a key is saved and its last four characters. */
    val saved: Flow<Map<AiProviderId, AiKeyPreview>>

    /** Saves [key] for [provider]; a blank key deletes it instead of storing emptiness. */
    suspend fun save(
        provider: AiProviderId,
        key: String,
    )

    suspend fun delete(provider: AiProviderId)

    /** Removes every key, for a wipe; called with the rest of the settings teardown. */
    suspend fun deleteAll()
}

/**
 * What a reader may see of a saved key: [lastFour] only, and never for a key short enough that the four
 * characters would be a large part of it.
 */
data class AiKeyPreview(
    val lastFour: String?,
)
