package com.still.studytimer.domain

import com.still.studytimer.data.AppState
import com.still.studytimer.data.ReelDayUsage
import com.still.studytimer.data.ReelsLimitMode
import com.still.studytimer.data.ReelsSettings
import com.still.studytimer.data.TimerMode
import com.still.studytimer.data.TimerStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object BlockLogic {

    const val MAX_ALLOWED_APPS = 3
    const val MAX_LIMITED_APPS = 60
    private const val MAX_PACKAGE_LENGTH = 200
    private const val MAX_REEL_COUNT = 100_000
    private const val MAX_REEL_SECONDS = 86_400

    private val PACKAGE_PATTERN = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+$")

    /** Apps that always stay reachable: phone, WhatsApp, alarm, system screens and launchers. */
    val EMERGENCY_AND_SYSTEM_PACKAGES: Set<String> = setOf(
        // Phone and emergency
        "com.android.dialer", "com.google.android.dialer", "com.samsung.android.dialer",
        "com.android.phone", "com.android.server.telecom", "com.android.incallui",
        "com.samsung.android.incallui", "com.android.emergency",
        "com.android.contacts", "com.google.android.contacts", "com.samsung.android.app.contacts",
        // WhatsApp
        "com.whatsapp", "com.whatsapp.w4b",
        // Clock and alarm
        "com.android.deskclock", "com.google.android.deskclock", "com.samsung.android.app.clockpack",
        "com.sec.android.app.clockpackage", "com.miui.clock", "com.coloros.alarmclock",
        "com.oneplus.deskclock", "com.oplus.alarmclock", "com.transsion.clock",
        // System UI, settings, launchers and installers
        "com.android.systemui", "com.android.settings", "com.android.launcher", "com.android.launcher3",
        "com.google.android.apps.nexuslauncher", "com.samsung.android.app.launcher",
        "com.sec.android.app.launcher", "com.miui.home", "com.mi.android.globallauncher",
        "com.oppo.launcher", "com.coloros.launcher", "com.oplus.launcher",
        "com.bbk.launcher2", "com.vivo.launcher", "com.huawei.android.launcher",
        "com.hihonor.android.launcher", "com.motorola.launcher3", "com.nothing.launcher",
        "net.oneplus.launcher", "com.oneplus.launcher", "com.asus.launcher",
        "com.transsion.hilauncher", "com.transsion.XOSLauncher", "com.transsion.itel.launcher",
        "com.teslacoilsw.launcher", "com.android.permissioncontroller",
        "com.google.android.permissioncontroller", "com.android.packageinstaller",
        "com.google.android.packageinstaller", "com.android.providers.downloads",
        "com.android.documentsui", "com.google.android.documentsui", "android", "com.android.bluetooth"
    )

    /** Apps that can show short videos. */
    val REELS_PACKAGES: Set<String> = setOf(
        "com.google.android.youtube",
        "com.instagram.android",
        "com.facebook.katana",
        "com.facebook.lite",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill"
    )

    /** Apps that show only short videos, so the whole app counts as reels. */
    val FULL_REELS_PACKAGES: Set<String> = setOf(
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill"
    )

    fun isValidPackageName(name: String): Boolean =
        name.length in 3..MAX_PACKAGE_LENGTH && PACKAGE_PATTERN.matches(name)

    fun cleanAllowedApps(packages: List<String>, ownPackage: String): List<String> =
        packages.asSequence()
            .map { it.trim() }
            .filter {
                isValidPackageName(it) &&
                    it != ownPackage &&
                    it !in EMERGENCY_AND_SYSTEM_PACKAGES
            }
            .distinct()
            .take(MAX_ALLOWED_APPS)
            .toList()

    fun cleanLimitedApps(packages: List<String>, ownPackage: String): List<String> =
        packages.asSequence()
            .map { it.trim() }
            .filter {
                isValidPackageName(it) &&
                    it != ownPackage &&
                    it !in EMERGENCY_AND_SYSTEM_PACKAGES
            }
            .distinct()
            .take(MAX_LIMITED_APPS)
            .toList()

    fun isFocusActive(state: AppState, nowElapsed: Long): Boolean {
        val timer = state.timer
        if (!state.blocker.enabled || !state.blocker.focusShield) return false
        if (timer.mode != TimerMode.FOCUS || timer.status != TimerStatus.RUNNING) return false
        val endAt = timer.endAtElapsed ?: return false
        return endAt > nowElapsed
    }

    fun isAllowedDuringFocus(
        packageName: String,
        allowedApps: List<String>,
        ownPackage: String,
        extraAllowed: Set<String> = emptySet()
    ): Boolean =
        packageName == ownPackage ||
            packageName in EMERGENCY_AND_SYSTEM_PACKAGES ||
            packageName in extraAllowed ||
            packageName in allowedApps

    fun isFocusBlocked(
        packageName: String,
        state: AppState,
        ownPackage: String,
        nowElapsed: Long,
        extraAllowed: Set<String> = emptySet()
    ): Boolean {
        if (packageName == ownPackage) return false
        if (!isFocusActive(state, nowElapsed)) return false
        return !isAllowedDuringFocus(packageName, state.blocker.allowedApps, ownPackage, extraAllowed)
    }

    fun isLimitedByPolicy(
        packageName: String,
        state: AppState,
        extraAllowed: Set<String> = emptySet()
    ): Boolean {
        val blocker = state.blocker
        if (!blocker.enabled || !blocker.dailyLimitEnabled) return false
        if (packageName in EMERGENCY_AND_SYSTEM_PACKAGES || packageName in extraAllowed) return false
        return packageName in blocker.limitedApps
    }

    fun shouldBlockForDailyLimit(
        packageName: String,
        state: AppState,
        usedMillisToday: Long,
        extraAllowed: Set<String> = emptySet()
    ): Boolean {
        if (!isLimitedByPolicy(packageName, state, extraAllowed)) return false
        val limitMillis = state.blocker.dailyLimitMinutes.coerceAtLeast(1) * 60_000L
        return usedMillisToday >= limitMillis
    }

    fun isReelApp(packageName: String): Boolean = packageName in REELS_PACKAGES

    fun isFullReelsApp(packageName: String): Boolean = packageName in FULL_REELS_PACKAGES

    /**
     * Count mode: [count] is the number of reels started today. The reel already
     * showing is allowed, so the limit is reached when count is above the daily
     * limit. A limit of 0 blocks the first reel.
     * Time mode: reached when today's watched seconds reach the limit.
     */
    fun reelLimitReached(
        mode: ReelsLimitMode,
        count: Int,
        seconds: Int,
        settings: ReelsSettings
    ): Boolean = when (mode) {
        ReelsLimitMode.COUNT -> count.coerceAtLeast(0) > settings.dailyCount.coerceAtLeast(0)
        ReelsLimitMode.TIME -> seconds.coerceAtLeast(0) >= settings.dailyMinutes.coerceAtLeast(0) * 60
    }

    fun normalizeReelUsage(usage: ReelDayUsage, todayKey: String): ReelDayUsage =
        if (usage.day == todayKey) {
            ReelDayUsage(
                day = todayKey,
                count = usage.count.coerceIn(0, MAX_REEL_COUNT),
                seconds = usage.seconds.coerceIn(0, MAX_REEL_SECONDS)
            )
        } else {
            ReelDayUsage(day = todayKey, count = 0, seconds = 0)
        }

    fun dayKey(nowMillis: Long, zone: ZoneId): String =
        Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate().toString()

    fun todayKey(zone: ZoneId): String = LocalDate.now(zone).toString()
}
