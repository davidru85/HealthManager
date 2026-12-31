package com.ruizurraca.healthmanager.navigation

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * FIX-029: every screen that opens another one names itself, so a screen that already left cannot
 * navigate. The graph resolves its ViewModels through Hilt, so the guard is on the source.
 */
class NavSourceWiringTest {
    private val source = File("src/main/kotlin/com/ruizurraca/healthmanager/navigation/HmApp.kt").readText()

    @Test
    fun `given the graph then no callback opens a screen without naming its source`() {
        // The two that remain are the declaration of openSingleTop and the call inside openFrom.
        assertEquals(2, Regex("""openSingleTop\(""").findAll(source).count())
    }

    @Test
    fun `given the graph then the twelve navigations name their source`() {
        assertEquals(12, Regex("""navController\.openFrom\(Routes\.""").findAll(source).count())
    }
}
