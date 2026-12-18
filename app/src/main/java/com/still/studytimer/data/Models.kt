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

data class AppState(
    val timer: TimerState = TimerState(),
    val settings: StudySettings = StudySettings(),
    val tasks: List<TaskItem> = emptyList(),
    val sessions: List<FocusSession> = emptyList(),
    val activeTaskId: Long? = null,
    val focusTag: String = FocusTags.DEFAULT
)
