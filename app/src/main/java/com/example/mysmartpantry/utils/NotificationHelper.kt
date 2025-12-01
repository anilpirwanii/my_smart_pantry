package com.example.mysmartpantry.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.mysmartpantry.R
import android.app.PendingIntent
import android.content.Intent
import com.example.mysmartpantry.MainActivity

object NotificationHelper {
    private const val CHANNEL_ID = "pantry_notifications"
    private const val CHANNEL_NAME = "Pantry Notifications"
    private const val CHANNEL_DESCRIPTION = "Notifications for expiry warnings and low stock alerts"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESCRIPTION
            }
            val notificationManager: NotificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun updateNotificationStatus(context: Context, enabled: Boolean) {
        createNotificationChannel(context)
        
        if (enabled) {
            // Check if notifications are actually enabled before sending
            val notificationManager = NotificationManagerCompat.from(context)
            if (notificationManager.areNotificationsEnabled()) {
                // Send a test notification to confirm notifications are enabled
                // This helps users verify that notifications are working
                sendNotification(
                    context,
                    "Notifications Enabled",
                    "You will now receive alerts for expiry warnings and low stock items."
                )
            }
        } else {
            // Cancel all notifications when disabled
            val notificationManager = NotificationManagerCompat.from(context)
            notificationManager.cancelAll()
        }
    }

    @RequiresPermission(android.Manifest.permission.POST_NOTIFICATIONS)
    fun sendNotification(context: Context, title: String, message: String) {
        createNotificationChannel(context)
        
        val notificationManager = NotificationManagerCompat.from(context)
        
        // Check if notifications are enabled before sending
        if (!notificationManager.areNotificationsEnabled()) {
            return
        }
        
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notifications)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        // Use a unique ID based on current time to avoid notification collisions
        val notificationId = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
        notificationManager.notify(notificationId, notification)
    }

    @RequiresPermission(android.Manifest.permission.POST_NOTIFICATIONS)
    fun sendExpiryWarning(context: Context, itemName: String, daysUntilExpiry: Int) {
        val message = "$itemName will expire in $daysUntilExpiry day${if (daysUntilExpiry > 1) "s" else ""}"
        sendNotification(context, "Expiry Warning", message)
    }

    @RequiresPermission(android.Manifest.permission.POST_NOTIFICATIONS)
    fun sendLowStockAlert(context: Context, itemName: String) {
        sendNotification(context, "Low Stock Alert", "$itemName is running low")
    }
}

