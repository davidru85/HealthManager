package com.ruizurraca.healthmanager.core.data.work

/** How the app asks for the expiry reminder; the test replaces it to count the calls. */
interface ReminderScheduler {
    fun scheduleDaily()

    fun cancel()
}
