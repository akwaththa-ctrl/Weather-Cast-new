package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.localization.AppLanguage
import com.example.localization.stringsFor
import com.example.model.AdminMessage
import com.example.model.Announcement
import com.example.model.AppUpdate
import com.example.model.UserSettings
import com.example.model.WeatherAlertItem
import com.example.model.WeatherAlertType

class WeatherNotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "lanka_weather_alerts"
        const val CHANNEL_ADMIN_MESSAGES = "lanka_weather_messages"
        const val EXTRA_OPEN_NOTICES = "extra_open_notices"
    }

    fun ensureChannel(language: AppLanguage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val strings = stringsFor(language)
            val alertChannel = NotificationChannel(
                CHANNEL_ID,
                strings.notificationsSection,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = strings.enableAlertsDesc
            }
            val messagesChannel = NotificationChannel(
                CHANNEL_ADMIN_MESSAGES,
                strings.announcementsAndMessagesTitle,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = strings.drawerAnnouncements
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(alertChannel)
            manager.createNotificationChannel(messagesChannel)
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun dispatchAlertsIfPermitted(alerts: List<WeatherAlertItem>, settings: UserSettings) {
        if (!settings.notificationsEnabled || !hasNotificationPermission()) return
        ensureChannel(settings.language)

        val filtered = alerts.filter { alert ->
            when (alert.type) {
                WeatherAlertType.HEAVY_RAIN -> settings.alertHeavyRain
                WeatherAlertType.THUNDERSTORM -> settings.alertThunderstorm
                WeatherAlertType.STRONG_WIND -> settings.alertStrongWind
                WeatherAlertType.CYCLONE, WeatherAlertType.FLOOD -> settings.alertCyclone
            }
        }

        filtered.take(3).forEachIndexed { idx, alert ->
            postNotification(
                channelId = CHANNEL_ID,
                id = 2000 + idx,
                title = alert.title,
                body = "${alert.description} • ${alert.source}",
                openNotices = false
            )
        }
    }

    /**
     * Posts Android notifications for unseen Admin Messages, Public Announcements, and App Updates.
     * Works both in foreground and in background (WorkManager when app is closed).
     * Returns the set of item keys that were processed so callers can persist them in DataStore.
     */
    fun dispatchAdminUpdateNotifications(
        announcements: List<Announcement>,
        messages: List<AdminMessage>,
        appUpdates: List<AppUpdate>,
        alreadyNotifiedIds: Set<String>,
        language: AppLanguage,
        postSystemNotifications: Boolean = true
    ): Set<String> {
        val newlySeenKeys = mutableSetOf<String>()
        val strings = stringsFor(language)
        val canPost = postSystemNotifications && hasNotificationPermission()
        if (canPost) {
            ensureChannel(language)
        }

        messages.take(10).forEach { msg ->
            if (msg.id.isNotBlank()) {
                val key = "msg_${msg.id}"
                if (key !in alreadyNotifiedIds) {
                    newlySeenKeys += key
                    if (canPost) {
                        postNotification(
                            channelId = CHANNEL_ADMIN_MESSAGES,
                            id = 4000 + (msg.id.hashCode() and 0x0FFF),
                            title = "${strings.messagesTabLabel}: ${msg.title}",
                            body = "${msg.senderName} — ${msg.body}",
                            openNotices = true
                        )
                    }
                }
            }
        }

        announcements.take(10).forEach { ann ->
            if (ann.id.isNotBlank() && ann.published) {
                val key = "ann_${ann.id}"
                if (key !in alreadyNotifiedIds) {
                    newlySeenKeys += key
                    if (canPost) {
                        postNotification(
                            channelId = CHANNEL_ADMIN_MESSAGES,
                            id = 5000 + (ann.id.hashCode() and 0x0FFF),
                            title = "${strings.noticesTabLabel}: ${ann.title}",
                            body = ann.body,
                            openNotices = true
                        )
                    }
                }
            }
        }

        appUpdates.take(5).forEach { upd ->
            if (upd.id.isNotBlank() && upd.published) {
                val key = "upd_${upd.id}"
                if (key !in alreadyNotifiedIds) {
                    newlySeenKeys += key
                    if (canPost) {
                        postNotification(
                            channelId = CHANNEL_ADMIN_MESSAGES,
                            id = 6000 + (upd.id.hashCode() and 0x0FFF),
                            title = "${strings.appUpdateAvailableTitle}: v${upd.versionName}",
                            body = upd.releaseNotes,
                            openNotices = true
                        )
                    }
                }
            }
        }

        return newlySeenKeys
    }

    fun sendTestNotification(language: AppLanguage): Boolean {
        if (!hasNotificationPermission()) return false
        ensureChannel(language)
        val strings = stringsFor(language)
        postNotification(
            channelId = CHANNEL_ID,
            id = 1099,
            title = strings.notifTestTitle,
            body = strings.notifTestBody,
            openNotices = false
        )
        return true
    }

    private fun postNotification(
        channelId: String,
        id: Int,
        title: String,
        body: String,
        openNotices: Boolean
    ) {
        try {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                if (openNotices) {
                    putExtra(EXTRA_OPEN_NOTICES, true)
                }
            }
            val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val pendingIntent = PendingIntent.getActivity(context, id, launchIntent, pendingFlags)

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        }
    }
}
