package com.still.studytimer.domain

import com.still.studytimer.data.WaterLog
import com.still.studytimer.data.WaterSettings
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaterLogicTest {

    private val zone: ZoneId = ZoneId.of("UTC")
    private val settings = WaterSettings(
        enabled = true,
        goalGlasses = 4,
        glassMl = 250,
        startHour = 8,
        endHour = 20
    )

    @Test
    fun reminderSlots_spreadEvenlyFromStartToEnd() {
        val slots = WaterLogic.reminderSlots(settings)
        assertEquals(
            listOf(
                LocalTime.of(8, 0),
                LocalTime.of(12, 0),
                LocalTime.of(16, 0),
                LocalTime.of(20, 0)
            ),
            slots
        )
    }

    @Test
    fun reminderSlots_withEightGlassesStartAtEightAndEndAtTwentyTwo() {
        val slots = WaterLogic.reminderSlots(settings.copy(goalGlasses = 8, startHour = 8, endHour = 22))
        assertEquals(8, slots.size)
        assertEquals(LocalTime.of(8, 0), slots.first())
        assertEquals(LocalTime.of(22, 0), slots.last())
    }

    @Test
    fun nextReminder_skipsPastSlotsAndMovesToTheNextOne() {
        val now = LocalDateTime.of(2026, 12, 18, 12, 30)
        val next = WaterLogic.nextReminder(now, zone, settings, WaterLog(day = "2026-12-18", glasses = 1))
        assertEquals(LocalDateTime.of(2026, 12, 18, 16, 0), next)
    }

    @Test
    fun nextReminder_waitsAfterTheLastGlass() {
        val now = LocalDateTime.of(2026, 12, 18, 11, 45)
        val drankAt = LocalDateTime.of(2026, 12, 18, 11, 40).atZone(zone).toInstant().toEpochMilli()
        val next = WaterLogic.nextReminder(
            now,
            zone,
            settings,
            WaterLog(day = "2026-12-18", glasses = 1, lastDrinkAt = drankAt)
        )
        // 12:00 is within 45 minutes of the last glass, so 16:00 comes next.
        assertEquals(LocalDateTime.of(2026, 12, 18, 16, 0), next)
    }

    @Test
    fun nextReminder_afterGoalMovesToTomorrowMorning() {
        val now = LocalDateTime.of(2026, 12, 18, 15, 0)
        val next = WaterLogic.nextReminder(now, zone, settings, WaterLog(day = "2026-12-18", glasses = 4))
        assertEquals(LocalDateTime.of(2026, 12, 19, 8, 0), next)
    }

    @Test
    fun nextReminder_fromYesterdaysLogStartsFreshToday() {
        val now = LocalDateTime.of(2026, 12, 18, 7, 0)
        val next = WaterLogic.nextReminder(now, zone, settings, WaterLog(day = "2026-12-17", glasses = 4))
        assertEquals(LocalDateTime.of(2026, 12, 18, 8, 0), next)
    }

    @Test
    fun nextReminder_returnsNullWhenRemindersAreOff() {
        val now = LocalDateTime.of(2026, 12, 18, 7, 0)
        assertNull(WaterLogic.nextReminder(now, zone, settings.copy(enabled = false), WaterLog()))
    }

    @Test
    fun glassesFor_resetsOnANewDay() {
        assertEquals(3, WaterLogic.glassesFor(WaterLog("2026-12-18", 3), "2026-12-18"))
        assertEquals(0, WaterLogic.glassesFor(WaterLog("2026-12-17", 8), "2026-12-18"))
        assertEquals(0, WaterLogic.glassesFor(WaterLog("", 0), "2026-12-18"))
    }

    @Test
    fun changeGlasses_addsRemovesAndClamps() {
        val now = LocalDateTime.of(2026, 12, 18, 9, 0).atZone(zone).toInstant().toEpochMilli()
        val empty = WaterLog()
        val one = WaterLogic.changeGlasses(empty, "2026-12-18", now, 1)
        assertEquals(WaterLog("2026-12-18", 1, now), one)

        val two = WaterLogic.changeGlasses(one, "2026-12-18", now + 1000, 1)
        assertEquals(2, two.glasses)

        val backToOne = WaterLogic.changeGlasses(two, "2026-12-18", now + 2000, -1)
        assertEquals(1, backToOne.glasses)

        val floor = WaterLogic.changeGlasses(backToOne, "2026-12-18", now + 3000, -5)
        assertEquals(0, floor.glasses)

        val oldDay = WaterLog("2026-12-17", 8, now)
        val reset = WaterLogic.changeGlasses(oldDay, "2026-12-18", now, 1)
        assertEquals(1, reset.glasses)
        assertEquals(now, reset.lastDrinkAt)
    }

    @Test
    fun progressAndTotals_areBounded() {
        assertEquals(0f, WaterLogic.progress(0, 8))
        assertEquals(0.5f, WaterLogic.progress(4, 8))
        assertEquals(1f, WaterLogic.progress(12, 8))
        assertEquals(0f, WaterLogic.progress(3, 0))
        assertEquals(2000, WaterLogic.totalMl(8, 250))
        assertFalse(WaterLogic.reminderSlots(settings).isEmpty())
        assertTrue(WaterLogic.reminderSlots(settings.copy(startHour = 20, endHour = 8)).isEmpty())
    }

    @Test
    fun sanitizeSettings_clampsOutOfRangeValues() {
        val cleaned = WaterLogic.sanitizeSettings(
            WaterSettings(enabled = true, goalGlasses = 99, glassMl = 5, startHour = 23, endHour = 1)
        )
        assertEquals(16, cleaned.goalGlasses)
        assertEquals(100, cleaned.glassMl)
        assertEquals(12, cleaned.startHour)
        assertEquals(16, cleaned.endHour)
        assertTrue(cleaned.endHour > cleaned.startHour)
        assertEquals(LocalDate.of(2026, 12, 18).toString(), "2026-12-18")
    }
}
