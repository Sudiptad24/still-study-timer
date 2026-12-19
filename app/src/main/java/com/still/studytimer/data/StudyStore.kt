package com.still.studytimer.data

import android.content.Context
import com.still.studytimer.domain.BlockLogic
import com.still.studytimer.domain.WaterLogic
import java.time.ZoneId
import org.json.JSONArray
import org.json.JSONObject

class StudyStore(context: Context) {

    private val appContext = context.applicationContext
    private val ownPackage = appContext.packageName
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun save(state: AppState) {
        runCatching {
            prefs.edit().putString(KEY_STATE, encode(state).toString()).apply()
        }
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    fun load(): AppState? {
        val raw = prefs.getString(KEY_STATE, null) ?: return null
        return runCatching { decode(JSONObject(raw)) }.getOrNull()
    }

    fun encodeBackup(state: AppState): String = JSONObject().apply {
        put("app", BACKUP_APP)
        put("format", BACKUP_FORMAT)
        put("exportedAt", System.currentTimeMillis())
        put("data", encode(state))
    }.toString()

    /** Accepts format 1 and format 2 backups. Missing fields fall back to defaults. */
    fun decodeBackup(raw: String): AppState? {
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        if (root.optString("app") != BACKUP_APP) return null
        val format = root.optInt("format", 0)
        if (format != 1 && format != BACKUP_FORMAT) return null
        val data = root.optJSONObject("data") ?: return null
        return runCatching { decode(data) }.getOrNull()
    }

    private fun encode(state: AppState): JSONObject = JSONObject().apply {
        put("version", 2)
        put("timer", JSONObject().apply {
            put("mode", state.timer.mode.name)
            put("status", state.timer.status.name)
            put("totalMillis", state.timer.totalMillis)
            put("remainingMillis", state.timer.remainingMillis)
            state.timer.endAtElapsed?.let { put("endAtElapsed", it) }
        })
        put("settings", JSONObject().apply {
            put("focusMinutes", state.settings.focusMinutes)
            put("shortBreakMinutes", state.settings.shortBreakMinutes)
            put("longBreakMinutes", state.settings.longBreakMinutes)
            put("dailyGoalSessions", state.settings.dailyGoalSessions)
            put("autoStartNext", state.settings.autoStartNext)
            put("chimeEnabled", state.settings.chimeEnabled)
            put("strictMode", state.settings.strictMode)
        })
        put("activeTaskId", state.activeTaskId ?: JSONObject.NULL)
        put("focusTag", state.focusTag)
        put("tasks", JSONArray().apply {
            state.tasks.forEach { task ->
                put(JSONObject().apply {
                    put("id", task.id)
                    put("title", task.title)
                    put("done", task.done)
                    put("createdAt", task.createdAt)
                })
            }
        })
        put("sessions", JSONArray().apply {
            state.sessions.forEach { session ->
                put(JSONObject().apply {
                    put("id", session.id)
                    put("completedAt", session.completedAt)
                    put("minutes", session.minutes)
                    put("tag", session.tag)
                })
            }
        })
        put("blocker", JSONObject().apply {
            put("enabled", state.blocker.enabled)
            put("focusShield", state.blocker.focusShield)
            put("dailyLimitEnabled", state.blocker.dailyLimitEnabled)
            put("dailyLimitMinutes", state.blocker.dailyLimitMinutes)
            put("allowedApps", JSONArray(state.blocker.allowedApps))
            put("limitedApps", JSONArray(state.blocker.limitedApps))
        })
        put("reels", JSONObject().apply {
            put("enabled", state.reels.enabled)
            put("mode", state.reels.mode.name)
            put("dailyCount", state.reels.dailyCount)
            put("dailyMinutes", state.reels.dailyMinutes)
        })
        put("reelUsage", JSONObject().apply {
            put("day", state.reelUsage.day)
            put("count", state.reelUsage.count)
            put("seconds", state.reelUsage.seconds)
        })
        put("waterSettings", JSONObject().apply {
            put("enabled", state.waterSettings.enabled)
            put("goalGlasses", state.waterSettings.goalGlasses)
            put("glassMl", state.waterSettings.glassMl)
            put("startHour", state.waterSettings.startHour)
            put("endHour", state.waterSettings.endHour)
        })
        put("waterLog", JSONObject().apply {
            put("day", state.waterLog.day)
            put("glasses", state.waterLog.glasses)
            put("lastDrinkAt", state.waterLog.lastDrinkAt ?: JSONObject.NULL)
        })
    }

    private fun decode(root: JSONObject): AppState {
        val timerJson = root.optJSONObject("timer") ?: JSONObject()
        val settingsJson = root.optJSONObject("settings") ?: JSONObject()

        val timer = TimerState(
            mode = enumOrDefault(timerJson.optString("mode"), TimerMode.FOCUS),
            status = enumOrDefault(timerJson.optString("status"), TimerStatus.IDLE),
            totalMillis = timerJson.optLong("totalMillis", 25 * 60_000L).coerceIn(1_000L, 24 * 60 * 60_000L),
            remainingMillis = timerJson.optLong("remainingMillis", 25 * 60_000L).coerceAtLeast(0L),
            endAtElapsed = if (timerJson.has("endAtElapsed") && !timerJson.isNull("endAtElapsed")) {
                timerJson.optLong("endAtElapsed")
            } else {
                null
            }
        )

        val settings = StudySettings(
            focusMinutes = settingsJson.optInt("focusMinutes", 25).coerceIn(15, 90),
            shortBreakMinutes = settingsJson.optInt("shortBreakMinutes", 5).coerceIn(3, 15),
            longBreakMinutes = settingsJson.optInt("longBreakMinutes", 15).coerceIn(10, 30),
            dailyGoalSessions = settingsJson.optInt("dailyGoalSessions", 4).coerceIn(2, 8),
            autoStartNext = settingsJson.optBoolean("autoStartNext", false),
            chimeEnabled = settingsJson.optBoolean("chimeEnabled", true),
            strictMode = settingsJson.optBoolean("strictMode", false)
        )

        val blocker = decodeBlocker(root.optJSONObject("blocker"))
        val reels = decodeReels(root.optJSONObject("reels"))
        val reelUsage = decodeReelUsage(root.optJSONObject("reelUsage"))
        val waterSettings = WaterLogic.sanitizeSettings(decodeWaterSettings(root.optJSONObject("waterSettings")))
        val waterLog = WaterLogic.sanitizeLog(decodeWaterLog(root.optJSONObject("waterLog")))

        val tasks = buildList {
            val array = root.optJSONArray("tasks") ?: JSONArray()
            for (i in 0 until array.length()) {
                if (size >= MAX_TASKS) break
                val item = array.optJSONObject(i) ?: continue
                val title = item.optString("title").trim()
                if (title.isEmpty()) continue
                add(
                    TaskItem(
                        id = item.optLong("id", i + 1L),
                        title = title.take(80),
                        done = item.optBoolean("done", false),
                        createdAt = item.optLong("createdAt", 0L)
                    )
                )
            }
        }

        val sessions = buildList {
            val array = root.optJSONArray("sessions") ?: JSONArray()
            val start = (array.length() - MAX_SESSIONS).coerceAtLeast(0)
            for (i in start until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                add(
                    FocusSession(
                        id = item.optLong("id", i + 1L),
                        completedAt = item.optLong("completedAt", 0L),
                        minutes = item.optInt("minutes", 0).coerceIn(1, 600),
                        tag = cleanTag(item.optString("tag"))
                    )
                )
            }
        }

        val activeTaskId = if (root.has("activeTaskId") && !root.isNull("activeTaskId")) {
            root.optLong("activeTaskId")
        } else {
            null
        }

        return AppState(
            timer = timer,
            settings = settings,
            tasks = tasks,
            sessions = sessions,
            activeTaskId = activeTaskId,
            focusTag = cleanTag(root.optString("focusTag")),
            blocker = blocker,
            reels = reels,
            reelUsage = reelUsage,
            waterSettings = waterSettings,
            waterLog = waterLog
        )
    }

    private fun decodeBlocker(json: JSONObject?): BlockerSettings {
        if (json == null) return BlockerSettings()
        return BlockerSettings(
            enabled = json.optBoolean("enabled", false),
            focusShield = json.optBoolean("focusShield", true),
            dailyLimitEnabled = json.optBoolean("dailyLimitEnabled", false),
            dailyLimitMinutes = json.optInt("dailyLimitMinutes", 30).coerceIn(15, 240),
            allowedApps = BlockLogic.cleanAllowedApps(readStringList(json.optJSONArray("allowedApps")), ownPackage),
            limitedApps = BlockLogic.cleanLimitedApps(readStringList(json.optJSONArray("limitedApps")), ownPackage)
        )
    }

    private fun decodeReels(json: JSONObject?): ReelsSettings {
        if (json == null) return ReelsSettings()
        return ReelsSettings(
            enabled = json.optBoolean("enabled", false),
            mode = enumOrDefault(json.optString("mode"), ReelsLimitMode.COUNT),
            dailyCount = json.optInt("dailyCount", 10).coerceIn(0, 200),
            dailyMinutes = json.optInt("dailyMinutes", 15).coerceIn(0, 180)
        )
    }

    private fun decodeReelUsage(json: JSONObject?): ReelDayUsage {
        if (json == null) return ReelDayUsage()
        val day = json.optString("day").trim()
        return ReelDayUsage(
            day = day,
            count = json.optInt("count", 0).coerceIn(0, 100_000),
            seconds = json.optInt("seconds", 0).coerceIn(0, 86_400)
        )
    }

    private fun decodeWaterSettings(json: JSONObject?): WaterSettings {
        if (json == null) return WaterSettings()
        return WaterSettings(
            enabled = json.optBoolean("enabled", false),
            goalGlasses = json.optInt("goalGlasses", 8).coerceIn(WaterLogic.GOAL_RANGE),
            glassMl = json.optInt("glassMl", 250).coerceIn(WaterLogic.GLASS_ML_RANGE),
            startHour = json.optInt("startHour", 8).coerceIn(WaterLogic.START_HOUR_RANGE),
            endHour = json.optInt("endHour", 22).coerceIn(WaterLogic.END_HOUR_RANGE)
        )
    }

    private fun decodeWaterLog(json: JSONObject?): WaterLog {
        if (json == null) return WaterLog()
        val day = json.optString("day").trim()
        val last = if (json.has("lastDrinkAt") && !json.isNull("lastDrinkAt")) {
            json.optLong("lastDrinkAt").takeIf { it > 0L }
        } else {
            null
        }
        return WaterLog(
            day = day,
            glasses = json.optInt("glasses", 0).coerceIn(0, WaterLogic.MAX_GLASSES_PER_DAY),
            lastDrinkAt = last
        )
    }

    private fun readStringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        val items = ArrayList<String>()
        val max = minOf(array.length(), 200)
        for (i in 0 until max) {
            val value = array.optString(i).trim()
            if (value.isNotEmpty()) items.add(value)
        }
        return items
    }

    private fun cleanTag(raw: String?): String {
        val tag = raw?.trim().orEmpty()
        return if (tag in FocusTags.PRESETS) tag else FocusTags.DEFAULT
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, fallback: T): T =
        runCatching { enumValueOf<T>(name ?: "") }.getOrDefault(fallback)

    companion object {
        const val MAX_SESSIONS = 400
        const val MAX_TASKS = 200
        const val BACKUP_FORMAT = 2
        private const val PREFS_NAME = "still_study_store"
        private const val KEY_STATE = "state"
        private const val BACKUP_APP = "still"

        fun currentReelUsage(usage: ReelDayUsage, nowMillis: Long = System.currentTimeMillis()): ReelDayUsage =
            BlockLogic.normalizeReelUsage(usage, BlockLogic.dayKey(nowMillis, ZoneId.systemDefault()))
    }
}
