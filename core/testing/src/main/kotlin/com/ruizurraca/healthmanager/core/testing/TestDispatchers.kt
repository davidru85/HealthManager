package com.ruizurraca.healthmanager.core.testing

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler

/** Schedulers sharing one virtual clock, so the three qualifiers advance together. */
class TestDispatchers(
    val scheduler: TestCoroutineScheduler = TestCoroutineScheduler(),
) {
    val io = StandardTestDispatcher(scheduler)
    val default = StandardTestDispatcher(scheduler)
    val main = StandardTestDispatcher(scheduler)
}
