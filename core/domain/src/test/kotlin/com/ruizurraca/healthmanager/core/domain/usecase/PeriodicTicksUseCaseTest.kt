package com.ruizurraca.healthmanager.core.domain.usecase

import kotlinx.coroutines.flow.take
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Duration
import kotlin.test.assertEquals

/**
 * QA-018's other half: the tick has to actually arrive. The dashboard test proves a tick re-evaluates
 * the age; this pins that the production ticker emits on its interval, so a screen opened once keeps
 * ageing for as long as it is visible.
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class PeriodicTicksUseCaseTest {
    @Test
    fun `given a one minute interval then three ticks arrive one minute apart`() =
        runTest {
            val started = testScheduler.currentTime
            val times = mutableListOf<Long>()

            PeriodicTicksUseCase(Duration.ofMinutes(1))()
                .take(3)
                .collect { times += testScheduler.currentTime }

            assertEquals(3, times.size, "three ticks, not more")
            // Virtual time: each tick lands one interval after the previous one, so the age line
            // advances by exactly the granularity the copy renders.
            assertEquals(listOf(60_000L, 120_000L, 180_000L), times.map { it - started })
        }

    @Test
    fun `given the default interval then it is one minute`() {
        // Finer than the minute would recompose the header without changing a character; coarser would
        // leave "just now" on screen long after it stopped being true.
        assertEquals(Duration.ofMinutes(1), PeriodicTicksUseCase.DEFAULT_INTERVAL)
    }
}
