package com.still.studytimer.block

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.still.studytimer.water.WaterNotifications

data class ProtectionFlags(
    val accessibility: Boolean,
    val overlay: Boolean,
    val dnd: Boolean,
    val usageAccess: Boolean,
    val notifications: Boolean,
    val exactAlarms: Boolean
)

object ProtectionStatus {

    fun read(context: Context): ProtectionFlags = ProtectionFlags(
        accessibility = isAccessibilityEnabled(context, BlockAccessibilityService::class.java),
        overlay = Settings.canDrawOverlays(context),
        dnd = StillDnd.hasAccess(context),
        usageAccess = UsageStatsHelper.hasUsageAccess(context),
        notifications = WaterNotifications.canNotify(context),
        exactAlarms = canScheduleExactAlarms(context)
    )

    fun isAccessibilityEnabled(context: Context, serviceClass: Class<*>): Boolean {
        val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            ?: return false
        val enabled = runCatching {
            manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        }.getOrNull() ?: return false
        return enabled.any { info ->
            val serviceInfo = info.resolveInfo?.serviceInfo
            serviceInfo != null &&
                serviceInfo.packageName == context.packageName &&
                serviceInfo.name == serviceClass.name
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val manager = context.getSystemService(AlarmManager::class.java) ?: return false
        return manager.canScheduleExactAlarms()
    }

    fun openAccessibilitySettings(context: Context) {
        launchSettings(context, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    fun openOverlaySettings(context: Context) {
        launchSettings(
            context,
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
        )
    }

    fun openDndSettings(context: Context) {
        launchSettings(context, Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
    }

    fun openUsageAccessSettings(context: Context) {
        launchSettings(context, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }

    fun openExactAlarmSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:${context.packageName}")
            )
        } else {
            Intent(Settings.ACTION_SETTINGS)
        }
        launchSettings(context, intent)
    }

    fun openNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        launchSettings(context, intent)
    }

    private fun launchSettings(context: Context, intent: Intent) {
        runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
