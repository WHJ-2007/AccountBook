package com.example.accountbook.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat

class NotificationListener : NotificationListenerService() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        // Ignore our own notifications
        if (sbn.packageName == packageName) return

        val notification = sbn.notification
        val extras = notification.extras ?: return

        val title = extras.getString(NotificationCompat.EXTRA_TITLE, "")
        val text = extras.getCharSequence(NotificationCompat.EXTRA_TEXT, "")?.toString() ?: ""
        val bigText = extras.getCharSequence(NotificationCompat.EXTRA_BIG_TEXT, "")?.toString() ?: ""

        val combinedText = if (bigText.isNotEmpty()) bigText else text

        val paymentInfo = PaymentInfoParser.parse(
            packageName = sbn.packageName,
            title = title,
            text = combinedText
        )

        if (paymentInfo != null) {
            PendingPaymentStore.pendingPayment = paymentInfo
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        // Not needed
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "支付监听服务",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = "用于自动识别支付信息"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "notification_listener"
        const val FOREGROUND_NOTIFICATION_ID = 1001
    }
}
