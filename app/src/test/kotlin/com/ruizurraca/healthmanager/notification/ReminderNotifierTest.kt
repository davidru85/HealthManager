package com.ruizurraca.healthmanager.notification

import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import assertk.assertThat
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** The copy is user-visible, so it must not carry a health value or a date. */
@RunWith(RobolectricTestRunner::class)
class ReminderNotifierTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun `given notifications disabled then the notifier reports disabled`() {
        val manager = context.getSystemService(NotificationManager::class.java)
        shadowOf(manager).setNotificationsEnabled(false)

        assertThat(ReminderNotifierImpl(context).areEnabled()).isFalse()
    }

    @Test
    fun `given notifications enabled and the permission granted then the notifier reports enabled`() {
        val manager = context.getSystemService(NotificationManager::class.java)
        shadowOf(manager).setNotificationsEnabled(true)
        // On Android 13+ the runtime grant is part of the answer, so the test must grant it too:
        // assuming it is granted by default would let a denial regression pass unnoticed.
        org.robolectric.Shadows
            .shadowOf(context as android.app.Application)
            .grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)

        assertThat(ReminderNotifierImpl(context).areEnabled()).isTrue()
    }

    @Test
    fun `given enabled but the runtime permission denied then the notifier reports disabled`() {
        val manager = context.getSystemService(NotificationManager::class.java)
        shadowOf(manager).setNotificationsEnabled(true)
        org.robolectric.Shadows
            .shadowOf(context as android.app.Application)
            .denyPermissions(android.Manifest.permission.POST_NOTIFICATIONS)

        assertThat(ReminderNotifierImpl(context).areEnabled()).isFalse()
    }

    @Test
    fun `given the copy then it names no number, date or health value`() {
        val title = context.getString(com.ruizurraca.healthmanager.R.string.sync_reminder_title)
        val text = context.getString(com.ruizurraca.healthmanager.R.string.sync_reminder_text)

        // A reminder that leaks a step count or a weight on a lock screen is a privacy defect.
        val combined = "$title $text"
        assertThat(Regex("\\d").containsMatchIn(combined)).isFalse()
    }
}
