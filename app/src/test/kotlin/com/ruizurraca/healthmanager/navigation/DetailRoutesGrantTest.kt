package com.ruizurraca.healthmanager.navigation

import java.io.File
import kotlin.test.Test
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
    fun `given the six list routes then opening one imports nothing`() {
        // ADR-032: a list shows what Room holds; only the footer's button asks for more. A route that
        // requested history while composing would import a year on every tap of the list.
        val source = File("src/main/kotlin/com/ruizurraca/healthmanager/navigation/DetailRoutes.kt").readText()

        assertFalse(source.contains("onOpened"))
        assertFalse(source.contains("requestFullHistory"))
    }
}
