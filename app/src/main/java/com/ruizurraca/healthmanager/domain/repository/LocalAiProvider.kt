package com.ruizurraca.healthmanager.domain.repository

/**
 * An [AiAnalysisProvider] that runs inference on-device.
 *
 * Kept as a separate contract from [RemoteAiProvider] so the routing/selection layer
 * depends on capabilities, not on a concrete engine: the on-device implementation can
 * be swapped (e.g. AICore today, another on-device runtime tomorrow) without changes
 * upstream.
 */
interface LocalAiProvider : AiAnalysisProvider {

    /** Whether on-device inference can be attempted on the current device. */
    override suspend fun isAvailable(): Boolean
}
