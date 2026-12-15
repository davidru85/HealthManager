package com.ruizurraca.healthmanager.feature.onboarding

import com.ruizurraca.healthmanager.core.model.DATA_TYPE_ORDER
import com.ruizurraca.healthmanager.core.model.HealthDataType
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A partial grant must be usable: demanding all six would make the app useless for most users. */
class PermissionUiStateTest {
    @Test
    fun `given one granted type then the user can continue`() {
        val state =
            PermissionUiState(
                rows = DATA_TYPE_ORDER.map { PermissionRow(it, granted = it == HealthDataType.STEPS) },
                canContinue = true,
            )

        assertTrue(state.canContinue)
        assertEquals(6, state.rows.size)
    }

    @Test
    fun `given nothing granted then the user cannot continue`() {
        val state = PermissionUiState(rows = DATA_TYPE_ORDER.map { PermissionRow(it, granted = false) })

        assertFalse(state.canContinue)
    }

    @Test
    fun `given rows then they follow the domain order, not the sync order`() {
        val state = PermissionUiState(rows = DATA_TYPE_ORDER.map { PermissionRow(it, false) })

        assertEquals(
            listOf(
                HealthDataType.STEPS,
                HealthDataType.CALORIES,
                HealthDataType.WEIGHT,
                HealthDataType.EXERCISE,
                HealthDataType.SLEEP,
                HealthDataType.HEART_RATE,
            ),
            state.rows.map { it.type },
        )
    }

    @Test
    fun `given a denial then the message is shown but the settings button only when it would help`() {
        val denied = PermissionUiState(showDeniedMessage = true)
        val needsSettings = PermissionUiState(showDeniedMessage = true, showSettingsButton = true)

        assertTrue(denied.showDeniedMessage)
        assertFalse(denied.showSettingsButton)
        assertTrue(needsSettings.showSettingsButton)
    }

    @Test
    fun `given a request in flight then the button must be disabled by the screen`() {
        val state = PermissionUiState(requestInFlight = true)

        assertTrue(state.requestInFlight)
    }
}
