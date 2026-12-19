package com.still.studytimer.data

import android.content.Context
import com.still.studytimer.domain.BlockLogic
import java.time.ZoneId

/**
 * Small prefs file for today's Reels/Shorts usage. The accessibility service
 * writes here so its updates never overwrite the main app state.
 */
class ReelUsageStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(nowMillis: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): ReelDayUsage {
        val todayKey = BlockLogic.dayKey(nowMillis, zone)
        val stored = ReelDayUsage(
            day = prefs.getString(KEY_DAY, "") ?: "",
            count = prefs.getInt(KEY_COUNT, 0),
            seconds = prefs.getInt(KEY_SECONDS, 0)
        )
        val normalized = BlockLogic.normalizeReelUsage(stored, todayKey)
        if (normalized != stored) save(normalized)
        return normalized
    }

    fun save(usage: ReelDayUsage) {
        prefs.edit()
            .putString(KEY_DAY, usage.day)
            .putInt(KEY_COUNT, usage.count)
            .putInt(KEY_SECONDS, usage.seconds)
            .apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val PREFS_NAME = "still_reel_usage"
        const val KEY_DAY = "day"
        const val KEY_COUNT = "count"
        const val KEY_SECONDS = "seconds"
    }
}
