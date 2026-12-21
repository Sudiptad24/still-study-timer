package com.still.studytimer.block

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import java.time.Instant
import java.time.ZoneId

object UsageStatsHelper {

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Time in the foreground today, from event pairs. Includes the current open session. */
    fun foregroundMillisToday(
        context: Context,
        packageName: String,
        nowWall: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        if (!hasUsageAccess(context)) return 0L
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return 0L
        val startOfDay = Instant.ofEpochMilli(nowWall).atZone(zone).toLocalDate()
            .atStartOfDay(zone).toInstant().toEpochMilli()
        val events = runCatching { manager.queryEvents(startOfDay, nowWall) }.getOrNull() ?: return 0L
        var total = 0L
        var resumedAt = 0L
        val activeClasses = mutableSetOf<String>()
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.packageName != packageName) continue
            val key = event.className?.takeIf { it.isNotBlank() } ?: packageName
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    if (activeClasses.isEmpty()) resumedAt = event.timeStamp
                    activeClasses.add(key)
                }
                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> {
                    activeClasses.remove(key)
                    if (activeClasses.isEmpty() && resumedAt > 0L) {
                        total += (event.timeStamp - resumedAt).coerceAtLeast(0L)
                        resumedAt = 0L
                    }
                }
            }
        }
        if (resumedAt > 0L) {
            total += (nowWall - resumedAt).coerceAtLeast(0L)
        }
        return total.coerceAtLeast(0L)
    }
}
