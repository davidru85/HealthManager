package com.ruizurraca.healthmanager.feature.onboarding

/**
 * What the background step decided. `SKIPPED` is a decision, not a failure: the app works without
 * background read and simply schedules differently, so it must not be treated as an error or a
 * reason to block Finish.
 */
enum class BackgroundDecision { UNDECIDED, GRANTED, SKIPPED }

/**
 * The background and history step. Every field is derived from the shared permission snapshot; nothing
 * here is stored in the ViewModel, so a re-entry after a revoke shows the truth rather than a memory.
 *
 * The rules that matter:
 * - unavailable background hides the card and leaves nothing blocked, because asking for a feature
 *   the device does not have is noise
 * - an available-but-undecided background disables Finish: the user must answer or press "Not now"
 * - a denial still allows Finish; the app degrades the schedule instead of the flow
 */
data class BackgroundStepUiState(
    val backgroundVisible: Boolean = false,
    val historyVisible: Boolean = false,
    val backgroundStatus: BackgroundDecision = BackgroundDecision.UNDECIDED,
    val historyGranted: Boolean = false,
    val notificationRationaleVisible: Boolean = false,
    val finishEnabled: Boolean = false,
    val requestInFlight: Boolean = false,
    val finishing: Boolean = false,
) {
    /** What the permission snapshot and the in-flight flags say, before the rules are applied. */
    data class Input(
        val backgroundFeatureAvailable: Boolean,
        val backgroundGranted: Boolean,
        val historyFeatureAvailable: Boolean,
        val historyGranted: Boolean,
        val decision: BackgroundDecision,
        val requestInFlight: Boolean = false,
        val finishing: Boolean = false,
    )

    companion object {
        /** Derives the whole state from one input object; see the class comment for the rules. */
        fun derive(input: Input): BackgroundStepUiState {
            val effective =
                when {
                    !input.backgroundFeatureAvailable -> BackgroundDecision.SKIPPED
                    input.backgroundGranted -> BackgroundDecision.GRANTED
                    else -> input.decision
                }
            val finish =
                !input.finishing &&
                    !input.requestInFlight &&
                    (effective != BackgroundDecision.UNDECIDED)
            return BackgroundStepUiState(
                backgroundVisible = input.backgroundFeatureAvailable,
                historyVisible = input.historyFeatureAvailable,
                backgroundStatus = effective,
                historyGranted = input.historyGranted,
                // The rationale is offered only after a denial or a skip, never after a grant.
                notificationRationaleVisible =
                    input.backgroundFeatureAvailable && effective == BackgroundDecision.SKIPPED,
                finishEnabled = finish,
                requestInFlight = input.requestInFlight,
                finishing = input.finishing,
            )
        }
    }
}
