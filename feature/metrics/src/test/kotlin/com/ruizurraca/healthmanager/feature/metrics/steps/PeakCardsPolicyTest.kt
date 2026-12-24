package com.ruizurraca.healthmanager.feature.metrics.steps

import org.junit.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * DESIGN §6.3: the two peak cards sit side by side and stack when they do not fit. "Fit" is a measured
 * fact: the hour range at `cardValue` plus the card's own padding must fit half of the row. The rule is
 * pure, so a Robolectric capture — which comes back transparent — is not what proves it.
 */
class PeakCardsPolicyTest {
    @Test
    fun `given a wide row then two thirds of a half fit side by side`() {
        assertTrue(PeakCardsPolicy.sideBySide(available = 600f, hourWidth = 200f, padding = 36f, gap = 12f))
    }

    @Test
    fun `given a range wider than half the row then the cards stack`() {
        // A 411 dp phone at xhdpi is 822 px; half of it minus the gap and the padding is what is left.
        assertFalse(PeakCardsPolicy.sideBySide(available = 822f, hourWidth = 500f, padding = 36f, gap = 12f))
    }

    @Test
    fun `given a half exactly as wide as the range and its padding then it still fits`() {
        // The boundary is inclusive: a card that fits exactly must not stack.
        assertTrue(PeakCardsPolicy.sideBySide(available = 448f, hourWidth = 170f, padding = 18f, gap = 12f))
    }
}
