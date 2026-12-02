package com.example.ompprototype

import android.app.Notification
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.mutableStateListOf
import java.util.Locale

internal data class OmpAlert(
    val key: String,
    val title: String,
    val body: String,
    val timestamp: Long
)

internal object OmpAlertStore {
    val alerts = mutableStateListOf<OmpAlert>()

    fun replaceAll(newAlerts: List<OmpAlert>) {
        alerts.clear()
        alerts.addAll(newAlerts)
    }

    fun upsert(alert: OmpAlert) {
        val oldIndex = alerts.indexOfFirst { it.key == alert.key }
        if (oldIndex >= 0) alerts.removeAt(oldIndex)
        alerts.add(0, alert)
        alerts.sortByDescending { it.timestamp }
    }

    fun remove(key: String) {
        alerts.removeAll { it.key == key }
    }
}

class OmpNotificationListener : NotificationListenerService() {
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onListenerConnected() {
        super.onListenerConnected()
        val active = activeNotifications.orEmpty()
            .mapNotNull(::toOmpAlert)
            .sortedByDescending { it.timestamp }
        mainHandler.post { OmpAlertStore.replaceAll(active) }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val alert = toOmpAlert(sbn)
        mainHandler.post {
            if (alert == null) OmpAlertStore.remove(sbn.key)
            else OmpAlertStore.upsert(alert)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        mainHandler.post { OmpAlertStore.remove(sbn.key) }
    }

    private fun toOmpAlert(sbn: StatusBarNotification): OmpAlert? {
        val notification = sbn.notification
        val packageName = sbn.packageName.lowercase(Locale.ROOT)
        val isCall = notification.category == Notification.CATEGORY_CALL ||
            packageName.contains("dialer") || packageName.contains("telecom")
        val isMessage = packageName.contains("messag") || packageName.contains("sms")
        if (!isCall && !isMessage) return null

        val extras = notification.extras
        val defaultTitle = if (isCall) "Call" else "Message"
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)
            ?.toString()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.take(80)
            ?: defaultTitle
        val body = (
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras.getCharSequence(Notification.EXTRA_TEXT)
            )?.toString()?.trim()?.take(180).orEmpty()

        return OmpAlert(
            key = sbn.key,
            title = title,
            body = body,
            timestamp = sbn.postTime
        )
    }
}
