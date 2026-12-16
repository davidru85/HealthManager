package com.ruizurraca.healthmanager.feature.settings

/** The data-lifecycle callbacks, grouped so the screen signature stays readable. */
data class DataActions(
    val openUnlink: () -> Unit = {},
    val dismissUnlink: () -> Unit = {},
    val unlink: () -> Unit = {},
    val keepRevoked: () -> Unit = {},
    val deleteRevoked: () -> Unit = {},
    val openWipe: () -> Unit = {},
    val dismissWipe: () -> Unit = {},
    val wipe: () -> Unit = {},
) {
    companion object {
        val NONE = DataActions()
    }
}
