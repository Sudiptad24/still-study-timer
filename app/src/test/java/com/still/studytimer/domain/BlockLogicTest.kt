package com.still.studytimer.domain

import com.still.studytimer.data.AppState
import com.still.studytimer.data.BlockerSettings
import com.still.studytimer.data.ReelDayUsage
import com.still.studytimer.data.ReelsLimitMode
import com.still.studytimer.data.ReelsSettings
import com.still.studytimer.data.TimerMode
import com.still.studytimer.data.TimerState
import com.still.studytimer.data.TimerStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockLogicTest {

    private val own = "com.still.studytimer"

    private fun focusState(
        status: TimerStatus = TimerStatus.RUNNING,
        mode: TimerMode = TimerMode.FOCUS,
        endAtElapsed: Long? = 10_000L,
        blocker: BlockerSettings = BlockerSettings(
            enabled = true,
            focusShield = true,
            allowedApps = listOf("com.example.notes")
        )
    ) = AppState(
        timer = TimerState(
            mode = mode,
            status = status,
            endAtElapsed = endAtElapsed
        ),
        blocker = blocker
    )

    @Test
    fun cleanAllowedApps_keepsThreeValidNonEmergencyApps() {
        val cleaned = BlockLogic.cleanAllowedApps(
            listOf(
                "com.example.notes",
                "com.whatsapp",
                "com.example.notes",
                "com.example.camera",
                "com.example.music",
                "com.example.map",
                "bad name",
                own
            ),
            own
        )
        assertEquals(
            listOf("com.example.notes", "com.example.camera", "com.example.music"),
            cleaned
        )
    }

    @Test
    fun isFocusActive_requiresRunningFocusWithShieldEnabledAndTimeLeft() {
        assertTrue(BlockLogic.isFocusActive(focusState(), nowElapsed = 5_000L))
        assertFalse(BlockLogic.isFocusActive(focusState(endAtElapsed = 5_000L), nowElapsed = 5_000L))
        assertFalse(BlockLogic.isFocusActive(focusState(status = TimerStatus.PAUSED), nowElapsed = 5_000L))
        assertFalse(BlockLogic.isFocusActive(focusState(mode = TimerMode.SHORT_BREAK), nowElapsed = 5_000L))
        assertFalse(
            BlockLogic.isFocusActive(
                focusState(blocker = BlockerSettings(enabled = false, focusShield = true)),
                nowElapsed = 5_000L
            )
        )
        assertFalse(
            BlockLogic.isFocusActive(
                focusState(blocker = BlockerSettings(enabled = true, focusShield = false)),
                nowElapsed = 5_000L
            )
        )
    }

    @Test
    fun isFocusBlocked_allowsOwnAppAllowedAppsAndEmergencyApps() {
        val state = focusState()
        assertFalse(BlockLogic.isFocusBlocked(own, state, own, nowElapsed = 5_000L))
        assertFalse(BlockLogic.isFocusBlocked("com.example.notes", state, own, nowElapsed = 5_000L))
        assertFalse(BlockLogic.isFocusBlocked("com.whatsapp", state, own, nowElapsed = 5_000L))
        assertFalse(BlockLogic.isFocusBlocked("com.android.dialer", state, own, nowElapsed = 5_000L))
        assertFalse(BlockLogic.isFocusBlocked("com.android.deskclock", state, own, nowElapsed = 5_000L))
        assertFalse(BlockLogic.isFocusBlocked("com.android.systemui", state, own, nowElapsed = 5_000L))
        assertTrue(BlockLogic.isFocusBlocked("com.example.game", state, own, nowElapsed = 5_000L))
        // Focus is over: nothing is blocked.
        assertFalse(BlockLogic.isFocusBlocked("com.example.game", state, own, nowElapsed = 20_000L))
    }

    @Test
    fun dailyLimit_blocksOnlyChosenNonEmergencyAppsAfterTheLimit() {
        val state = AppState(
            blocker = BlockerSettings(
                enabled = true,
                dailyLimitEnabled = true,
                dailyLimitMinutes = 30,
                limitedApps = listOf("com.instagram.android", "com.android.deskclock")
            )
        )
        assertTrue(BlockLogic.shouldBlockForDailyLimit("com.instagram.android", state, 30 * 60_000L))
        assertTrue(BlockLogic.shouldBlockForDailyLimit("com.instagram.android", state, 31 * 60_000L))
        assertFalse(BlockLogic.shouldBlockForDailyLimit("com.instagram.android", state, 29 * 60_000L))
        assertFalse(BlockLogic.shouldBlockForDailyLimit("com.example.notes", state, 90 * 60_000L))
        assertFalse(BlockLogic.shouldBlockForDailyLimit("com.android.deskclock", state, 90 * 60_000L))
        val off = state.copy(blocker = state.blocker.copy(dailyLimitEnabled = false))
        assertFalse(BlockLogic.shouldBlockForDailyLimit("com.instagram.android", off, 90 * 60_000L))
        val masterOff = state.copy(blocker = state.blocker.copy(enabled = false))
        assertFalse(BlockLogic.shouldBlockForDailyLimit("com.instagram.android", masterOff, 90 * 60_000L))
    }

    @Test
    fun reelLimitReached_countModeAllowsTheDailyNumberOfReels() {
        val settings = ReelsSettings(enabled = true, mode = ReelsLimitMode.COUNT, dailyCount = 3)
        assertFalse(BlockLogic.reelLimitReached(ReelsLimitMode.COUNT, 0, 0, settings))
        assertFalse(BlockLogic.reelLimitReached(ReelsLimitMode.COUNT, 3, 0, settings))
        assertTrue(BlockLogic.reelLimitReached(ReelsLimitMode.COUNT, 4, 0, settings))

        val blockAll = settings.copy(dailyCount = 0)
        assertFalse(BlockLogic.reelLimitReached(ReelsLimitMode.COUNT, 0, 0, blockAll))
        assertTrue(BlockLogic.reelLimitReached(ReelsLimitMode.COUNT, 1, 0, blockAll))
    }

    @Test
    fun reelLimitReached_timeModeBlocksAtTheLimit() {
        val settings = ReelsSettings(enabled = true, mode = ReelsLimitMode.TIME, dailyMinutes = 15)
        assertFalse(BlockLogic.reelLimitReached(ReelsLimitMode.TIME, 99, 15 * 60 - 1, settings))
        assertTrue(BlockLogic.reelLimitReached(ReelsLimitMode.TIME, 0, 15 * 60, settings))
        val blockAll = settings.copy(dailyMinutes = 0)
        assertTrue(BlockLogic.reelLimitReached(ReelsLimitMode.TIME, 0, 0, blockAll))
    }

    @Test
    fun normalizeReelUsage_resetsOnANewDayAndClampsValues() {
        val sameDay = BlockLogic.normalizeReelUsage(
            ReelDayUsage("2026-12-18", count = 4, seconds = 120),
            "2026-12-18"
        )
        assertEquals(ReelDayUsage("2026-12-18", 4, 120), sameDay)

        val newDay = BlockLogic.normalizeReelUsage(
            ReelDayUsage("2026-12-17", count = 40, seconds = 900),
            "2026-12-18"
        )
        assertEquals(ReelDayUsage("2026-12-18", 0, 0), newDay)

        val clamped = BlockLogic.normalizeReelUsage(
            ReelDayUsage("2026-12-18", count = -5, seconds = 999_999),
            "2026-12-18"
        )
        assertEquals(0, clamped.count)
        assertEquals(86_400, clamped.seconds)
    }

    @Test
    fun isReelApp_matchesKnownShortVideoApps() {
        assertTrue(BlockLogic.isReelApp("com.google.android.youtube"))
        assertTrue(BlockLogic.isReelApp("com.instagram.android"))
        assertTrue(BlockLogic.isReelApp("com.facebook.katana"))
        assertTrue(BlockLogic.isReelApp("com.zhiliaoapp.musically"))
        assertFalse(BlockLogic.isReelApp("com.example.notes"))
    }

    @Test
    fun extraAllowed_keepsDynamicHomeLaunchersAlwaysUnblocked() {
        val customLauncher = "com.custom.myhome"
        val focus = focusState()
        assertTrue(BlockLogic.isFocusBlocked(customLauncher, focus, own, nowElapsed = 5_000L))
        assertFalse(
            BlockLogic.isFocusBlocked(
                customLauncher,
                focus,
                own,
                nowElapsed = 5_000L,
                extraAllowed = setOf(customLauncher)
            )
        )

        val limited = AppState(
            blocker = BlockerSettings(
                enabled = true,
                dailyLimitEnabled = true,
                dailyLimitMinutes = 30,
                limitedApps = listOf(customLauncher)
            )
        )
        assertFalse(
            BlockLogic.shouldBlockForDailyLimit(
                customLauncher,
                limited,
                usedMillisToday = 60 * 60_000L,
                extraAllowed = setOf(customLauncher)
            )
        )
        // Common OEM launchers are also always allowed.
        assertFalse(BlockLogic.isFocusBlocked("com.oplus.launcher", focus, own, nowElapsed = 5_000L))
        assertFalse(BlockLogic.isFocusBlocked("com.coloros.launcher", focus, own, nowElapsed = 5_000L))
        assertFalse(BlockLogic.isFocusBlocked("com.mi.android.globallauncher", focus, own, nowElapsed = 5_000L))
        assertFalse(BlockLogic.isFocusBlocked("com.bbk.launcher2", focus, own, nowElapsed = 5_000L))
        assertFalse(BlockLogic.isFocusBlocked("com.transsion.XOSLauncher", focus, own, nowElapsed = 5_000L))
    }
}
