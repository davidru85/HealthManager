package com.ruizurraca.healthmanager.navigation

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.ruizurraca.healthmanager.core.model.HealthDataType
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/**
 * DESIGN §14.8: the shared container keys are **typed** — the data type for a card, the data type plus the
 * route argument for a row — so the two ends of a transform (a list and the detail it opens) build the
 * same key from different information. Equality is the whole mechanism; these tests pin it, and pin that
 * a card key can never match a record key.
 */
@RunWith(RobolectricTestRunner::class)
class SharedContainerTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given the two ends of a record then they build the same key`() {
        // The list holds a LocalDate and turns it into a route argument; the detail reads the argument
        // back. Both must agree, or the row never grows into its detail.
        val fromList =
            SharedContainerKey.Record(
                HealthDataType.STEPS,
                java.time.LocalDate
                    .of(2026, 12, 1)
                    .toString(),
            )
        val fromRoute = SharedContainerKey.Record(HealthDataType.STEPS, "2026-12-01")

        assertEquals(fromList, fromRoute)
        assertEquals(fromList.hashCode(), fromRoute.hashCode())
    }

    @Test
    fun `given two different types then their record keys differ`() {
        assertNotEquals(
            SharedContainerKey.Record(HealthDataType.SLEEP, "s-1"),
            SharedContainerKey.Record(HealthDataType.EXERCISE, "s-1"),
        )
    }

    @Test
    fun `given a card and a record then the keys never match`() {
        assertNotEquals<SharedContainerKey>(
            SharedContainerKey.Metric(HealthDataType.STEPS),
            SharedContainerKey.Record(HealthDataType.STEPS, ""),
        )
        assertNotEquals<SharedContainerKey>(
            SharedContainerKey.Metric(HealthDataType.WEIGHT),
            SharedContainerKey.Record(HealthDataType.WEIGHT, "72"),
        )
    }

    /**
     * DESIGN §14.8: "if the source is not on screen, the pair shows its cross-fade only, with no error."
     * The mechanism is that [hmSharedContainer] falls back to an unchanged modifier without a scope and
     * without a visibility, which is exactly the case of a preview and of a detail whose row was removed.
     */
    @Test
    fun `given no scope or no visibility then the container modifier is the plain one`() {
        composeRule.setContent {
            com.ruizurraca.healthmanager.core.designsystem.HmTheme(dynamicColor = false) {
                val plain =
                    Modifier.hmSharedContainer(
                        key = SharedContainerKey.Record(HealthDataType.STEPS, "2026-12-01"),
                        visibility = null,
                        shape = MaterialTheme.shapes.small,
                        spec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    )
                assertEquals(Modifier, plain)
            }
        }
    }
}
