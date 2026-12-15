package com.ruizurraca.healthmanager.core.data.notification

/**
 * The reminder surface. `areEnabled` folds in both the system switch and the POST_NOTIFICATIONS
 * denial, so the worker never shows something the user has forbidden.
 */
interface ReminderNotifier {
    fun areEnabled(): Boolean

    fun show()
}
