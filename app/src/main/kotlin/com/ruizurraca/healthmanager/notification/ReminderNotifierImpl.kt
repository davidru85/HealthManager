package com.ruizurraca.healthmanager.notification

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ruizurraca.healthmanager.R
import com.ruizurraca.healthmanager.core.data.notification.ReminderNotifier
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The reminder surface. `areEnabled` folds in both the system switch and a POST_NOTIFICATIONS
 * denial: on Android 13+ that permission is a runtime grant, and showing without it throws.
 *
 * The copy names no health value and no date, and the icon is the platform's own so no artwork is
 * invented for a surface the design has not approved.
 */
@Singleton
class ReminderNotifierImpl
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : ReminderNotifier {
        override fun areEnabled(): Boolean {
            // minSdk is 34, so POST_NOTIFICATIONS is always a runtime grant here: no API check.
            val systemEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
            val runtimeGranted =
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            return systemEnabled && runtimeGranted
        }

        override fun show() {
            ensureChannel()
            val intent =
                context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launch ->
                    PendingIntent.getActivity(
                        context,
                        0,
                        launch,
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    )
                }
            val notification =
                NotificationCompat
                    .Builder(context, CHANNEL)
                    .setSmallIcon(android.R.drawable.ic_popup_sync)
                    .setContentTitle(context.getString(R.string.sync_reminder_title))
                    .setContentText(context.getString(R.string.sync_reminder_text))
                    .setContentIntent(intent)
                    .setAutoCancel(true)
                    .build()
            // The permission can be revoked between `areEnabled` and this call, and showing without
            // it throws. The inline check is what the lint rule recognises and what actually guards.
            val granted =
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
            if (granted) {
                NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            }
        }

        private fun ensureChannel() {
            val channel =
                NotificationChannelCompat
                    .Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                    .setName(context.getString(R.string.sync_reminder_channel))
                    .build()
            NotificationManagerCompat.from(context).createNotificationChannel(channel)
        }

        private companion object {
            const val CHANNEL = "sync_reminders"
            const val NOTIFICATION_ID = 1001
        }
    }
