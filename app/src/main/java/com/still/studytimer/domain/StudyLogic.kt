package com.still.studytimer.domain

import com.still.studytimer.data.FocusSession
import com.still.studytimer.data.FocusTags
import com.still.studytimer.data.StudySettings
import com.still.studytimer.data.TimerMode
import com.still.studytimer.data.TimerState
import com.still.studytimer.data.TimerStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

data class DayFocus(
    val date: LocalDate,
    val minutes: Int,
    val sessions: Int
)

data class TagFocus(
    val tag: String,
    val minutes: Int,
    val sessions: Int
)

object StudyLogic {

    fun formatClock(remainingMillis: Long): String {
        val totalSeconds = (remainingMillis.coerceAtLeast(0L) + 999L) / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    fun formatMinutesTotal(minutes: Int): String {
        val safeMinutes = minutes.coerceAtLeast(0)
        val hours = safeMinutes / 60
        val rest = safeMinutes % 60
        return when {
            hours > 0 && rest > 0 -> "${hours}h ${rest}m"
            hours > 0 -> "${hours}h"
            else -> "${rest}m"
        }
    }

    fun greetingForHour(hour: Int): String = when (hour) {
        in 5..11 -> "Good morning."
        in 12..16 -> "Good afternoon."
        in 17..22 -> "Good evening."
        else -> "A quiet night."
    }

    fun lastSevenDays(
        sessions: List<FocusSession>,
        today: LocalDate,
        zone: ZoneId
    ): List<DayFocus> {
        val grouped = sessions.groupBy { sessionDate(it, zone) }
        return (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val daySessions = grouped[date].orEmpty()
            DayFocus(
                date = date,
                minutes = daySessions.sumOf { it.minutes.coerceAtLeast(0) },
                sessions = daySessions.size
            )
        }
    }

    fun minutesOn(sessions: List<FocusSession>, day: LocalDate, zone: ZoneId): Int =
        sessions.filter { sessionDate(it, zone) == day }.sumOf { it.minutes.coerceAtLeast(0) }

    fun sessionsOn(sessions: List<FocusSession>, day: LocalDate, zone: ZoneId): Int =
        sessions.count { sessionDate(it, zone) == day }

    fun totalFocusMinutes(sessions: List<FocusSession>): Int =
        sessions.sumOf { it.minutes.coerceAtLeast(0) }

    fun currentStreak(sessions: List<FocusSession>, today: LocalDate, zone: ZoneId): Int {
        val activeDays = sessions.map { sessionDate(it, zone) }.toSet()
        val start = when {
            today in activeDays -> today
            today.minusDays(1) in activeDays -> today.minusDays(1)
            else -> return 0
        }
        var streak = 0
        var cursor = start
        while (cursor in activeDays) {
            streak += 1
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun tagSummary(
        sessions: List<FocusSession>,
        today: LocalDate,
        zone: ZoneId
    ): List<TagFocus> {
        val start = today.minusDays(6)
        return sessions
            .filter { sessionDate(it, zone) in start..today }
            .groupBy { it.tag.trim().ifEmpty { FocusTags.DEFAULT } }
            .map { (tag, items) ->
                TagFocus(
                    tag = tag,
                    minutes = items.sumOf { it.minutes.coerceAtLeast(0) },
                    sessions = items.size
                )
            }
            .sortedWith(compareByDescending<TagFocus> { it.minutes }.thenBy { it.tag })
    }

    fun isStrictLocked(timer: TimerState, settings: StudySettings): Boolean =
        settings.strictMode && timer.mode == TimerMode.FOCUS && timer.status == TimerStatus.RUNNING

    fun nextModeAfter(mode: TimerMode, completedFocusSessionsToday: Int): TimerMode = when (mode) {
        TimerMode.FOCUS -> {
            if (completedFocusSessionsToday > 0 && completedFocusSessionsToday % 4 == 0) {
                TimerMode.LONG_BREAK
            } else {
                TimerMode.SHORT_BREAK
            }
        }
        TimerMode.SHORT_BREAK, TimerMode.LONG_BREAK -> TimerMode.FOCUS
    }

    private fun sessionDate(session: FocusSession, zone: ZoneId): LocalDate =
        Instant.ofEpochMilli(session.completedAt).atZone(zone).toLocalDate()
}
