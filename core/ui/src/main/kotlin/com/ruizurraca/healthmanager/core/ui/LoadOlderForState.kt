package com.ruizurraca.healthmanager.core.ui

import com.ruizurraca.healthmanager.core.model.LoadOlderState

/**
 * The footer's state for a screen: a list with rows to grow offers more; a skeleton, a failure or a
 * missing grant does not. One implementation, so the six lists cannot disagree about when "load older"
 * appears.
 */
fun loadOlderForState(
    hasRows: Boolean,
    loadOlder: LoadOlderState,
): LoadOlderState = if (hasRows) loadOlder else LoadOlderState.HIDDEN
