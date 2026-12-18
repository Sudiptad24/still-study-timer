package com.still.studytimer.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class StudyStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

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

    fun decodeBackup(raw: String): AppState? {
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        if (root.optString("app") != BACKUP_APP) return null
        if (root.optInt("format", 0) != BACKUP_FORMAT) return null
        val data = root.optJSONObject("data") ?: return null
        return runCatching { decode(data) }.getOrNull()
    }

    private fun encode(state: AppState): JSONObject = JSONObject().apply {
        put("version", 1)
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
    }

    private fun decode(root: JSONObject): AppState {
        val timerJson = root.optJSONObject("timer") ?: JSONObject()
        val settingsJson = root.optJSONObject("settings") ?: JSONObject()

        val timer = TimerState(
            mode = enumOrDefault(timerJson.optString("mode"), TimerMode.FOCUS),
            status = enumOrDefault(timerJson.optString("status"), TimerStatus.IDLE),
            totalMillis = timerJson.optLong("totalMillis", 25 * 60_000L).coerceAtLeast(1_000L),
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

        val tasks = buildList {
            val array = root.optJSONArray("tasks") ?: JSONArray()
            for (i in 0 until array.length()) {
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
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                add(
                    FocusSession(
                        id = item.optLong("id", i + 1L),
                        completedAt = item.optLong("completedAt", 0L),
                        minutes = item.optInt("minutes", 0).coerceAtLeast(1),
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
            focusTag = cleanTag(root.optString("focusTag"))
        )
    }

    private fun cleanTag(raw: String?): String {
        val tag = raw?.trim().orEmpty()
        return if (tag in FocusTags.PRESETS) tag else FocusTags.DEFAULT
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, fallback: T): T =
        runCatching { enumValueOf<T>(name ?: "") }.getOrDefault(fallback)

    private companion object {
        const val PREFS_NAME = "still_study_store"
        const val KEY_STATE = "state"
        const val BACKUP_APP = "still"
        const val BACKUP_FORMAT = 1
    }
}
