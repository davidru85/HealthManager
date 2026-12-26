package com.ruizurraca.healthmanager.navigation

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/**
 * A list route that passes an empty grant lambda shows a button that does nothing. The routes resolve
 * their ViewModels through Hilt, so the cheapest guard is on the source itself.
 */
class DetailRoutesGrantTest {
    @Test
    fun `given the metric routes then no grant button is wired to an empty lambda`() {
        val source = File("src/main/kotlin/com/ruizurraca/healthmanager/navigation/DetailRoutes.kt").readText()

        assertFalse(source.contains("onGrant = {}"))
    }

    @Test
    fun `given the six list routes then each one reports that it was opened`() {
        val source = File("src/main/kotlin/com/ruizurraca/healthmanager/navigation/DetailRoutes.kt").readText()

        assertEquals(6, source.split("LaunchedEffect(viewModel) { viewModel.onOpened() }").size - 1)
    }
}
