package com.still.studytimer.water

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.still.studytimer.data.StudyStore
import com.still.studytimer.domain.WaterLogic
import java.time.LocalDateTime
import java.time.ZoneId

object WaterReminderScheduler {

    private const val REQUEST_CODE = 7301

    /** Schedules the next reminder, or clears the alarm when reminders are off. */
    fun reschedule(context: Context) {
        val app = context.applicationContext
        val state = runCatching { StudyStore(app).load() }.getOrNull()
        val alarmManager = app.getSystemService(AlarmManager::class.java)
        val pending = pendingIntent(app, PendingIntent.FLAG_UPDATE_CURRENT)
        if (alarmManager == null) return
        runCatching { alarmManager.cancel(pending) }
        if (state == null || !state.waterSettings.enabled) return

        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now(zone)
        val next = WaterLogic.nextReminder(now, zone, state.waterSettings, state.waterLog) ?: return
        val triggerAt = next.atZone(zone).toInstant().toEpochMilli()
        if (triggerAt <= System.currentTimeMillis()) return

        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        val scheduled = runCatching {
            if (exact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
            true
        }.getOrDefault(false)
        if (!scheduled) {
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        }
    }

    fun cancel(context: Context) {
        val app = context.applicationContext
        val alarmManager = app.getSystemService(AlarmManager::class.java) ?: return
        val pending = pendingIntent(app, PendingIntent.FLAG_UPDATE_CURRENT)
        runCatching { alarmManager.cancel(pending) }
        pending.cancel()
    }

    private fun pendingIntent(context: Context, flag: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, WaterReminderReceiver::class.java),
            flag or PendingIntent.FLAG_IMMUTABLE
        )
}
