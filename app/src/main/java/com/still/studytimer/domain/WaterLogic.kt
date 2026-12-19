package com.still.studytimer.domain

import com.still.studytimer.data.WaterLog
import com.still.studytimer.data.WaterSettings
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object WaterLogic {

    const val DRINK_REST_MINUTES = 45L
    val GOAL_RANGE = 4..16
    val GLASS_ML_RANGE = 100..500
    const val GLASS_ML_STEP = 50
    val START_HOUR_RANGE = 5..12
    val END_HOUR_RANGE = 16..23
    const val MAX_GLASSES_PER_DAY = 30

    fun todayKey(nowMillis: Long, zone: ZoneId): String =
        Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate().toString()

    fun glassesFor(log: WaterLog, todayKey: String): Int =
        if (log.day == todayKey) log.glasses.coerceIn(0, MAX_GLASSES_PER_DAY) else 0

    fun totalMl(glasses: Int, glassMl: Int): Int =
        glasses.coerceAtLeast(0) * glassMl.coerceAtLeast(0)

    fun progress(glasses: Int, goal: Int): Float =
        if (goal <= 0) 0f else (glasses.toFloat() / goal.toFloat()).coerceIn(0f, 1f)

    fun changeGlasses(log: WaterLog, todayKey: String, nowMillis: Long, delta: Int): WaterLog {
        val current = glassesFor(log, todayKey)
        val next = (current + delta).coerceIn(0, MAX_GLASSES_PER_DAY)
        if (next == current && log.day == todayKey) return log
        return WaterLog(
            day = todayKey,
            glasses = next,
            lastDrinkAt = when {
                delta > 0 -> nowMillis
                log.day == todayKey -> log.lastDrinkAt
                else -> null
            }
        )
    }

    /** Reminder slots spread evenly from the start hour to the end hour, one per glass. */
    fun reminderSlots(settings: WaterSettings): List<LocalTime> {
        val goal = settings.goalGlasses.coerceIn(GOAL_RANGE)
        val startMin = settings.startHour.coerceIn(0, 23) * 60
        val endMin = settings.endHour.coerceIn(0, 23) * 60
        if (endMin < startMin) return emptyList()
        if (goal == 1) return listOf(LocalTime.of(startMin / 60, startMin % 60))
        val step = (endMin - startMin).toDouble() / (goal - 1).toDouble()
        return (0 until goal).map { index ->
            val minute = Math.round(startMin + step * index).toInt().coerceIn(0, 23 * 60 + 59)
            LocalTime.of(minute / 60, minute % 60)
        }
    }

    /**
     * The next reminder after [now]. Past slots are skipped. Slots within
     * [DRINK_REST_MINUTES] after the last glass are skipped too. When today's
     * goal is done, the first slot of tomorrow comes next.
     */
    fun nextReminder(
        now: LocalDateTime,
        zone: ZoneId,
        settings: WaterSettings,
        log: WaterLog
    ): LocalDateTime? {
        if (!settings.enabled) return null
        val slots = reminderSlots(settings)
        if (slots.isEmpty()) return null
        val today = now.toLocalDate()
        val key = today.toString()
        val glasses = glassesFor(log, key)
        val goal = settings.goalGlasses.coerceIn(GOAL_RANGE)
        if (glasses < goal) {
            val restAfter = log.lastDrinkAt?.let { millis ->
                Instant.ofEpochMilli(millis).atZone(zone).toLocalDateTime()
                    .plusMinutes(DRINK_REST_MINUTES)
            }
            val nextToday = slots.asSequence()
                .map { LocalDateTime.of(today, it) }
                .firstOrNull { candidate ->
                    candidate.isAfter(now) && (restAfter == null || !candidate.isBefore(restAfter))
                }
            if (nextToday != null) return nextToday
        }
        return LocalDateTime.of(today.plusDays(1), slots.first())
    }

    fun formatSlot(time: LocalTime): String =
        time.format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))

    fun formatHour(hour: Int): String =
        String.format(Locale.US, "%02d:00", hour.coerceIn(0, 23))

    fun sanitizeSettings(settings: WaterSettings): WaterSettings {
        val goal = settings.goalGlasses.coerceIn(GOAL_RANGE)
        val ml = settings.glassMl.coerceIn(GLASS_ML_RANGE)
        val start = settings.startHour.coerceIn(START_HOUR_RANGE)
        val end = settings.endHour.coerceIn(END_HOUR_RANGE)
        return settings.copy(
            goalGlasses = goal,
            glassMl = ml,
            startHour = start,
            endHour = if (end <= start) END_HOUR_RANGE.last else end
        )
    }

    fun sanitizeLog(log: WaterLog): WaterLog =
        log.copy(glasses = log.glasses.coerceIn(0, MAX_GLASSES_PER_DAY))

    fun dayLabel(date: LocalDate): String = date.toString()
}
