package com.still.studytimer.water

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.still.studytimer.data.StudyStore
import com.still.studytimer.domain.BlockLogic
import com.still.studytimer.domain.WaterLogic
import java.time.ZoneId

class WaterReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext
        val state = runCatching { StudyStore(app).load() }.getOrNull() ?: return
        val settings = state.waterSettings
        if (!settings.enabled) return

        val zone = ZoneId.systemDefault()
        val todayKey = BlockLogic.dayKey(System.currentTimeMillis(), zone)
        val glasses = WaterLogic.glassesFor(state.waterLog, todayKey)
        if (glasses < settings.goalGlasses) {
            WaterNotifications.showReminder(app, glasses, settings.goalGlasses, settings.glassMl)
        }
        // Move the alarm to the next slot, or to tomorrow morning.
        WaterReminderScheduler.reschedule(app)
    }
}
