package com.ruizurraca.healthmanager.core.model.ai

import assertk.assertThat
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import org.junit.Test
import java.time.LocalDate

class AiPayloadTest {
    private val empty =
        AiPayload(
            scope = AiScope.Dashboard,
            period = AiPeriod(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15)),
        )

    @Test
    fun `given a payload with no rows then hasData is false`() {
        assertThat(empty.hasData).isFalse()
    }

    @Test
    fun `given a payload with one row then hasData is true`() {
        assertThat(empty.copy(steps = listOf(AiSteps(LocalDate.of(2026, 12, 14), 0))).hasData).isTrue()
    }
}
