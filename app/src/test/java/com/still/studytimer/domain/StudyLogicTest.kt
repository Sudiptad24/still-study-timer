package com.still.studytimer.domain

import com.still.studytimer.data.FocusSession
import com.still.studytimer.data.FocusTags
import com.still.studytimer.data.StudySettings
import com.still.studytimer.data.TimerMode
import com.still.studytimer.data.TimerState
import com.still.studytimer.data.TimerStatus
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class StudyLogicTest {

    private val zone: ZoneId = ZoneId.of("UTC")
    private val today: LocalDate = LocalDate.of(2026, 12, 17)

    private fun session(
        id: Long,
        day: LocalDate,
        minutes: Int = 25,
        hour: Int = 10,
        tag: String = FocusTags.DEFAULT
    ): FocusSession {
        val millis = LocalDateTime.of(day.year, day.month, day.dayOfMonth, hour, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
        return FocusSession(id = id, completedAt = millis, minutes = minutes, tag = tag)
    }

    @Test
    fun formatClock_roundsUpPartialSecondsAndPads() {
        assertEquals("25:00", StudyLogic.formatClock(25 * 60_000L))
        assertEquals("01:01", StudyLogic.formatClock(61_000L))
        assertEquals("00:01", StudyLogic.formatClock(300L))
        assertEquals("00:00", StudyLogic.formatClock(0L))
        assertEquals("00:00", StudyLogic.formatClock(-500L))
    }

    @Test
    fun formatMinutesTotal_usesHoursAndMinutes() {
        assertEquals("0m", StudyLogic.formatMinutesTotal(0))
        assertEquals("45m", StudyLogic.formatMinutesTotal(45))
        assertEquals("1h", StudyLogic.formatMinutesTotal(60))
        assertEquals("2h 5m", StudyLogic.formatMinutesTotal(125))
    }

    @Test
    fun greetingForHour_changesAcrossTheDay() {
        assertEquals("Good morning.", StudyLogic.greetingForHour(8))
        assertEquals("Good afternoon.", StudyLogic.greetingForHour(14))
        assertEquals("Good evening.", StudyLogic.greetingForHour(20))
        assertEquals("A quiet night.", StudyLogic.greetingForHour(2))
    }

    @Test
    fun lastSevenDays_returnsOldestToNewestWithTotals() {
        val sessions = listOf(
            session(1, today, minutes = 25),
            session(2, today, minutes = 50),
            session(3, today.minusDays(2), minutes = 25),
            session(4, today.minusDays(8), minutes = 90)
        )

        val days = StudyLogic.lastSevenDays(sessions, today, zone)

        assertEquals(7, days.size)
        assertEquals(today.minusDays(6), days.first().date)
        assertEquals(today, days.last().date)
        assertEquals(75, days.last().minutes)
        assertEquals(2, days.last().sessions)
        assertEquals(25, days[4].minutes)
        assertEquals(0, days[0].minutes)
    }

    @Test
    fun minutesAndSessionsOn_filterSingleDay() {
        val sessions = listOf(
            session(1, today, minutes = 25),
            session(2, today, minutes = 25),
            session(3, today.minusDays(1), minutes = 50)
        )

        assertEquals(50, StudyLogic.minutesOn(sessions, today, zone))
        assertEquals(2, StudyLogic.sessionsOn(sessions, today, zone))
        assertEquals(0, StudyLogic.sessionsOn(sessions, today.plusDays(1), zone))
    }

    @Test
    fun currentStreak_countsConsecutiveDaysFromTodayOrYesterday() {
        val activeDays = listOf(
            session(1, today),
            session(2, today.minusDays(1)),
            session(3, today.minusDays(2)),
            session(4, today.minusDays(4))
        )
        assertEquals(3, StudyLogic.currentStreak(activeDays, today, zone))

        val missedToday = listOf(
            session(5, today.minusDays(1)),
            session(6, today.minusDays(2))
        )
        assertEquals(2, StudyLogic.currentStreak(missedToday, today, zone))

        val olderOnly = listOf(session(7, today.minusDays(2)))
        assertEquals(0, StudyLogic.currentStreak(olderOnly, today, zone))
    }

    @Test
    fun nextModeAfter_usesLongBreakEveryFourthFocusSession() {
        assertEquals(TimerMode.SHORT_BREAK, StudyLogic.nextModeAfter(TimerMode.FOCUS, 0))
        assertEquals(TimerMode.SHORT_BREAK, StudyLogic.nextModeAfter(TimerMode.FOCUS, 3))
        assertEquals(TimerMode.LONG_BREAK, StudyLogic.nextModeAfter(TimerMode.FOCUS, 4))
        assertEquals(TimerMode.SHORT_BREAK, StudyLogic.nextModeAfter(TimerMode.FOCUS, 5))
        assertEquals(TimerMode.LONG_BREAK, StudyLogic.nextModeAfter(TimerMode.FOCUS, 8))
        assertEquals(TimerMode.FOCUS, StudyLogic.nextModeAfter(TimerMode.SHORT_BREAK, 4))
        assertEquals(TimerMode.FOCUS, StudyLogic.nextModeAfter(TimerMode.LONG_BREAK, 4))
    }

    @Test
    fun totalFocusMinutes_sumsAllSessions() {
        val sessions = listOf(
            session(1, today, minutes = 25),
            session(2, today.minusDays(3), minutes = 50)
        )
        assertEquals(75, StudyLogic.totalFocusMinutes(sessions))
    }

    @Test
    fun tagSummary_groupsLastSevenDaysAndSortsByMinutes() {
        val sessions = listOf(
            session(1, today, minutes = 25, tag = "Theory"),
            session(2, today, minutes = 50, tag = "Practice"),
            session(3, today.minusDays(2), minutes = 25, tag = "Theory"),
            session(4, today.minusDays(8), minutes = 90, tag = "Reading"),
            session(5, today.minusDays(1), minutes = 15, tag = "Review")
        )

        val summary = StudyLogic.tagSummary(sessions, today, zone)

        assertEquals(3, summary.size)
        assertEquals(TagFocus("Practice", 50, 1), summary[0])
        assertEquals(TagFocus("Theory", 50, 2), summary[1])
        assertEquals(TagFocus("Review", 15, 1), summary[2])
    }

    @Test
    fun isStrictLocked_onlyBlocksRunningFocusWithStrictMode() {
        val focus = TimerState(mode = TimerMode.FOCUS, status = TimerStatus.RUNNING)
        val strict = StudySettings(strictMode = true)

        assertEquals(true, StudyLogic.isStrictLocked(focus, strict))
        assertEquals(false, StudyLogic.isStrictLocked(focus, StudySettings(strictMode = false)))
        assertEquals(
            false,
            StudyLogic.isStrictLocked(focus.copy(status = TimerStatus.PAUSED), strict)
        )
        assertEquals(
            false,
            StudyLogic.isStrictLocked(
                TimerState(mode = TimerMode.SHORT_BREAK, status = TimerStatus.RUNNING),
                strict
            )
        )
    }
}
