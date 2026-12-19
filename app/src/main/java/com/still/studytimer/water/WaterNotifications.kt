package com.still.studytimer.water

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.still.studytimer.MainActivity
import com.still.studytimer.R

object WaterNotifications {

    const val CHANNEL_ID = "water_reminders"
    const val EXTRA_OPEN_TAB = "open_tab"
    const val EXTRA_LOG_WATER = "log_water"
    const val TAB_WATER = "water"
    private const val NOTIFICATION_ID = 4201
    private const val REQUEST_OPEN = 11
    private const val REQUEST_LOG = 12

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Water reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Gentle reminders to drink water through the day."
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun canNotify(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return manager.areNotificationsEnabled()
    }

    fun showReminder(context: Context, glasses: Int, goal: Int, glassMl: Int) {
        if (!canNotify(context)) return
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, TAB_WATER)
        }
        val logIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, TAB_WATER)
            putExtra(EXTRA_LOG_WATER, true)
        }
        val openPending = PendingIntent.getActivity(
            context,
            REQUEST_OPEN,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val logPending = PendingIntent.getActivity(
            context,
            REQUEST_LOG,
            logIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val safeGlasses = glasses.coerceAtLeast(0)
        val safeGoal = goal.coerceAtLeast(1)
        val left = (safeGoal - safeGlasses).coerceAtLeast(1)
        val totalMl = safeGoal * glassMl.coerceAtLeast(0)
        val text = if (safeGlasses == 0) {
            "Start with one glass. Your goal is $safeGoal glasses ($totalMl ml) today."
        } else {
            "You have $safeGlasses of $safeGoal glasses today. $left to go."
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_water)
            .setContentTitle("Time for a glass of water")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setColor(0xFF2E8CA3.toInt())
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(0, "Log a glass", logPending)
            .build()
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching { manager.notify(NOTIFICATION_ID, notification) }
    }

    fun cancel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching { manager.cancel(NOTIFICATION_ID) }
    }
}
