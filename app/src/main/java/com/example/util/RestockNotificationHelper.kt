package com.example.util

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
import com.example.data.model.ProductEntity

object RestockNotificationHelper {
    private const val CHANNEL_ID = "mkmart_restock_alerts"
    private const val CHANNEL_NAME = "Stock & Restock Reminders"
    private const val CHANNEL_DESC = "Alerts when items hit Khatam (0 stock) or drop below minimum stock."
    private const val NOTIFICATION_ID = 4102

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_DESC
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showRestockSummaryNotification(
        context: Context,
        storeName: String,
        khatamItems: List<ProductEntity>,
        lowItems: List<ProductEntity>,
        customReminderCount: Int
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val totalAlert = khatamItems.size + lowItems.size
        val title = when {
            khatamItems.isNotEmpty() -> "$storeName: ${khatamItems.size} Khatam & ${lowItems.size} Low Stock"
            lowItems.isNotEmpty() -> "$storeName: ${lowItems.size} Low Stock Items to Restock"
            customReminderCount > 0 -> "$storeName: $customReminderCount Restock Reminder(s)"
            else -> "$storeName: All Stock Levels Healthy"
        }

        val summaryLines = buildList {
            khatamItems.take(3).forEach {
                add("KHATAM: ${it.name} (Restore +${it.orderQtyNeeded})")
            }
            lowItems.take(2).forEach {
                add("LOW: ${it.name} (${it.stock}/${it.minStock} left)")
            }
            if (isEmpty()) {
                add("No urgent items right now. Great job keeping shelves full!")
            }
        }

        val contentText = if (totalAlert > 0) {
            "Tap to restore stock for $totalAlert item(s) now."
        } else {
            "All inventory levels are above minimum stock."
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val inboxStyle = NotificationCompat.InboxStyle().setBigContentTitle(title)
        summaryLines.forEach { inboxStyle.addLine(it) }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(inboxStyle)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
