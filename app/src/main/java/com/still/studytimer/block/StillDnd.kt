package com.still.studytimer.block

import android.app.NotificationManager
import android.content.Context

/**
 * Turns Do Not Disturb on while a focus session runs, then puts the phone
 * back to the filter it had before. If DND was already on, it is left alone.
 */
object StillDnd {

    private const val PREFS = "still_dnd"
    private const val KEY_CHANGED = "changed"
    private const val KEY_PREVIOUS = "previous"

    fun hasAccess(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        return manager.isNotificationPolicyAccessGranted
    }

    fun sync(context: Context, shouldBeOn: Boolean) {
        if (shouldBeOn) turnOn(context) else restore(context)
    }

    fun turnOn(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        if (!manager.isNotificationPolicyAccessGranted) return false
        return runCatching {
            val current = manager.currentInterruptionFilter
            val alreadyOn = current != NotificationManager.INTERRUPTION_FILTER_ALL &&
                current != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
            if (!alreadyOn) {
                val prefs = context.applicationContext
                    .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                prefs.edit()
                    .putInt(KEY_PREVIOUS, current)
                    .putBoolean(KEY_CHANGED, true)
                    .apply()
                manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            }
            true
        }.getOrDefault(false)
    }

    fun restore(context: Context) {
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_CHANGED, false)) return
        val previous = prefs.getInt(KEY_PREVIOUS, NotificationManager.INTERRUPTION_FILTER_ALL)
        prefs.edit()
            .putBoolean(KEY_CHANGED, false)
            .remove(KEY_PREVIOUS)
            .apply()
        val manager = app.getSystemService(NotificationManager::class.java) ?: return
        if (!manager.isNotificationPolicyAccessGranted) return
        runCatching { manager.setInterruptionFilter(previous) }
    }
}
