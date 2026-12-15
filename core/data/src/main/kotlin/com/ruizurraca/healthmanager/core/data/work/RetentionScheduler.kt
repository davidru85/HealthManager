package com.ruizurraca.healthmanager.core.data.work

/** How the app asks for the heart-rate retention pass; the test replaces it to count calls. */
interface RetentionScheduler {
    fun scheduleDaily()

    fun cancel()
}
