package com.still.studytimer.data

enum class TimerMode(val displayName: String) {
    FOCUS("Focus"),
    SHORT_BREAK("Short break"),
    LONG_BREAK("Long break")
}

enum class TimerStatus {
    IDLE, RUNNING, PAUSED, COMPLETED
}

object FocusTags {
    const val DEFAULT = "General"
    val PRESETS = listOf("General", "Theory", "Practice", "Reading", "Review")
}

enum class ReelsLimitMode(val displayName: String) {
    COUNT("Reel count"),
    TIME("Watch time")
}

data class TimerState(
    val mode: TimerMode = TimerMode.FOCUS,
    val status: TimerStatus = TimerStatus.IDLE,
    val totalMillis: Long = 25 * 60_000L,
    val remainingMillis: Long = 25 * 60_000L,
    val endAtElapsed: Long? = null
)

data class TaskItem(
    val id: Long,
    val title: String,
    val done: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class FocusSession(
    val id: Long,
    val completedAt: Long,
    val minutes: Int,
    val tag: String = FocusTags.DEFAULT
)

data class StudySettings(
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val dailyGoalSessions: Int = 4,
    val autoStartNext: Boolean = false,
    val chimeEnabled: Boolean = true,
    val strictMode: Boolean = false
) {
    fun durationMinutes(mode: TimerMode): Int = when (mode) {
        TimerMode.FOCUS -> focusMinutes
        TimerMode.SHORT_BREAK -> shortBreakMinutes
        TimerMode.LONG_BREAK -> longBreakMinutes
    }
}

data class BlockerSettings(
    val enabled: Boolean = false,
    val focusShield: Boolean = true,
    val dailyLimitEnabled: Boolean = false,
    val dailyLimitMinutes: Int = 30,
    val allowedApps: List<String> = emptyList(),
    val limitedApps: List<String> = emptyList()
)

data class ReelsSettings(
    val enabled: Boolean = false,
    val mode: ReelsLimitMode = ReelsLimitMode.COUNT,
    val dailyCount: Int = 10,
    val dailyMinutes: Int = 15
)

data class ReelDayUsage(
    val day: String = "",
    val count: Int = 0,
    val seconds: Int = 0
)

data class WaterSettings(
    val enabled: Boolean = false,
    val goalGlasses: Int = 8,
    val glassMl: Int = 250,
    val startHour: Int = 8,
    val endHour: Int = 22
)

data class WaterLog(
    val day: String = "",
    val glasses: Int = 0,
    val lastDrinkAt: Long? = null
)

data class AppState(
    val timer: TimerState = TimerState(),
    val settings: StudySettings = StudySettings(),
    val tasks: List<TaskItem> = emptyList(),
    val sessions: List<FocusSession> = emptyList(),
    val activeTaskId: Long? = null,
    val focusTag: String = FocusTags.DEFAULT,
    val blocker: BlockerSettings = BlockerSettings(),
    val reels: ReelsSettings = ReelsSettings(),
    val reelUsage: ReelDayUsage = ReelDayUsage(),
    val waterSettings: WaterSettings = WaterSettings(),
    val waterLog: WaterLog = WaterLog()
)
