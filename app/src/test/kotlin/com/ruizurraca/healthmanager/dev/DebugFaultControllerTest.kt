package com.ruizurraca.healthmanager.dev

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DebugFaultControllerTest {
    private val controller = DebugFaultController()

    @Test
    fun `given nothing armed when consuming then nothing fires`() {
        assertFalse(controller.consumeSyncFailure())
        assertFalse(controller.consumeTokenInvalidation())
    }

    @Test
    fun `given a sync failure armed then it fires exactly once`() {
        controller.armSyncFailure()

        assertTrue(controller.consumeSyncFailure())
        assertFalse(controller.consumeSyncFailure())
    }

    @Test
    fun `given a token invalidation armed then it fires exactly once`() {
        controller.armTokenInvalidation()

        assertTrue(controller.consumeTokenInvalidation())
        assertFalse(controller.consumeTokenInvalidation())
    }

    @Test
    fun `given both armed when resetting then neither fires`() {
        controller.armSyncFailure()
        controller.armTokenInvalidation()

        controller.reset()

        assertFalse(controller.consumeSyncFailure())
        assertFalse(controller.consumeTokenInvalidation())
    }

    @Test
    fun `given armed state then the snapshot names each flag`() {
        controller.armSyncFailure()

        val snapshot = controller.snapshot()

        assertTrue(snapshot.contains("failNextSync=true"))
        assertTrue(snapshot.contains("invalidateStepsToken=false"))
    }
}
