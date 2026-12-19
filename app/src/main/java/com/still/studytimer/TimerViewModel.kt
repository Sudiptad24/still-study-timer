package com.still.studytimer

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.still.studytimer.block.StillDnd
import com.still.studytimer.data.AppState
import com.still.studytimer.data.BlockerSettings
import com.still.studytimer.data.FocusSession
import com.still.studytimer.data.FocusTags
import com.still.studytimer.data.ReelDayUsage
import com.still.studytimer.data.ReelUsageStore
import com.still.studytimer.data.ReelsLimitMode
import com.still.studytimer.data.StudyStore
import com.still.studytimer.data.TaskItem
import com.still.studytimer.data.TimerMode
import com.still.studytimer.data.TimerState
import com.still.studytimer.data.TimerStatus
import com.still.studytimer.data.WaterLog
import com.still.studytimer.data.WaterSettings
import com.still.studytimer.domain.BlockLogic
import com.still.studytimer.domain.StudyLogic
import com.still.studytimer.domain.WaterLogic
import com.still.studytimer.water.WaterNotifications
import com.still.studytimer.water.WaterReminderScheduler
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TimerViewModel(app: Application) : AndroidViewModel(app) {

    private val store = StudyStore(app)
    private val reelUsageStore = ReelUsageStore(app)
    private val initial = restoreState()

    private val _state = MutableStateFlow(initial)
    val state: StateFlow<AppState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val _tabRequest = MutableStateFlow<String?>(null)
    val tabRequest: StateFlow<String?> = _tabRequest.asStateFlow()

    private var lastSavedSecond = displayedSeconds(initial.timer.remainingMillis)

    init {
        syncDnd(_state.value)
        runCatching { WaterReminderScheduler.reschedule(getApplication()) }
        viewModelScope.launch {
            while (isActive) {
                delay(200L)
                tick()
            }
        }
    }

    fun requestTab(tab: String) {
        _tabRequest.value = tab
    }

    fun clearTabRequest() {
        _tabRequest.value = null
    }

    fun currentReelUsage(): ReelDayUsage = reelUsageStore.load()

    fun toggleStartPause() {
        val current = _state.value
        val timer = current.timer
        val now = SystemClock.elapsedRealtime()
        when (timer.status) {
            TimerStatus.IDLE, TimerStatus.PAUSED -> {
                val remaining = timer.remainingMillis.coerceIn(1L, timer.totalMillis)
                applyState(
                    current.copy(
                        timer = timer.copy(
                            status = TimerStatus.RUNNING,
                            remainingMillis = remaining,
                            endAtElapsed = now + remaining
                        )
                    )
                )
            }
            TimerStatus.RUNNING -> {
                if (StudyLogic.isStrictLocked(timer, current.settings)) {
                    _events.tryEmit(STRICT_LOCKED_MESSAGE)
                } else {
                    pauseTimer(now)
                }
            }
            TimerStatus.COMPLETED -> startNextSession()
        }
    }

    fun resetTimer() {
        val current = _state.value
        if (current.timer.status == TimerStatus.IDLE) return
        if (StudyLogic.isStrictLocked(current.timer, current.settings)) {
            _events.tryEmit(STRICT_LOCKED_MESSAGE)
            return
        }
        applyState(current.copy(timer = idleTimer(current.timer.mode, current)))
    }

    fun selectMode(mode: TimerMode) {
        val current = _state.value
        if (current.timer.status == TimerStatus.RUNNING) return
        if (mode == current.timer.mode) return
        applyState(current.copy(timer = idleTimer(mode, current)))
    }

    fun selectFocusPreset(minutes: Int) {
        updateDuration(TimerMode.FOCUS, minutes)
    }

    fun setFocusMinutes(minutes: Int) {
        updateDuration(TimerMode.FOCUS, minutes)
    }

    fun setShortBreakMinutes(minutes: Int) {
        updateDuration(TimerMode.SHORT_BREAK, minutes)
    }

    fun setLongBreakMinutes(minutes: Int) {
        updateDuration(TimerMode.LONG_BREAK, minutes)
    }

    fun setDailyGoal(sessions: Int) {
        val current = _state.value
        applyState(current.copy(settings = current.settings.copy(dailyGoalSessions = sessions.coerceIn(2, 8))))
    }

    fun setAutoStartNext(enabled: Boolean) {
        val current = _state.value
        applyState(current.copy(settings = current.settings.copy(autoStartNext = enabled)))
    }

    fun setChimeEnabled(enabled: Boolean) {
        val current = _state.value
        applyState(current.copy(settings = current.settings.copy(chimeEnabled = enabled)))
    }

    fun setStrictMode(enabled: Boolean) {
        val current = _state.value
        if (current.timer.status == TimerStatus.RUNNING) return
        applyState(current.copy(settings = current.settings.copy(strictMode = enabled)))
    }

    fun selectFocusTag(tag: String) {
        val current = _state.value
        if (current.timer.status == TimerStatus.RUNNING) return
        if (tag !in FocusTags.PRESETS) return
        applyState(current.copy(focusTag = tag))
    }

    // region App blocker

    fun setBlockerEnabled(enabled: Boolean) {
        updateBlocker { it.copy(enabled = enabled) }
    }

    fun setFocusShield(enabled: Boolean) {
        updateBlocker { it.copy(focusShield = enabled) }
    }

    fun setDailyLimitEnabled(enabled: Boolean) {
        updateBlocker { it.copy(dailyLimitEnabled = enabled) }
    }

    fun setDailyLimitMinutes(minutes: Int) {
        updateBlocker { it.copy(dailyLimitMinutes = minutes.coerceIn(15, 240)) }
    }

    fun setAllowedApps(packages: List<String>) {
        val own = getApplication<Application>().packageName
        updateBlocker { it.copy(allowedApps = BlockLogic.cleanAllowedApps(packages, own)) }
    }

    fun setLimitedApps(packages: List<String>) {
        val own = getApplication<Application>().packageName
        updateBlocker { it.copy(limitedApps = BlockLogic.cleanLimitedApps(packages, own)) }
    }

    private fun updateBlocker(transform: (BlockerSettings) -> BlockerSettings) {
        val current = _state.value
        val updated = transform(current.blocker)
        if (updated == current.blocker) return
        applyState(current.copy(blocker = updated))
    }

    // endregion

    // region Reels blocker

    fun setReelsEnabled(enabled: Boolean) {
        updateReels { it.copy(enabled = enabled) }
    }

    fun setReelsMode(mode: ReelsLimitMode) {
        updateReels { it.copy(mode = mode) }
    }

    fun setReelsDailyCount(count: Int) {
        updateReels { it.copy(dailyCount = count.coerceIn(0, 200)) }
    }

    fun setReelsDailyMinutes(minutes: Int) {
        updateReels { it.copy(dailyMinutes = minutes.coerceIn(0, 180)) }
    }

    private fun updateReels(transform: (com.still.studytimer.data.ReelsSettings) -> com.still.studytimer.data.ReelsSettings) {
        val current = _state.value
        val updated = transform(current.reels)
        if (updated == current.reels) return
        applyState(current.copy(reels = updated))
    }

    // endregion

    // region Water

    fun addWaterGlass() {
        changeWater(1)
    }

    fun removeWaterGlass() {
        changeWater(-1)
    }

    private fun changeWater(delta: Int) {
        val current = _state.value
        val now = System.currentTimeMillis()
        val key = WaterLogic.todayKey(now, ZoneId.systemDefault())
        val nextLog = WaterLogic.changeGlasses(current.waterLog, key, now, delta)
        if (nextLog == current.waterLog) return
        applyState(current.copy(waterLog = nextLog))
        if (current.waterSettings.enabled) {
            runCatching { WaterReminderScheduler.reschedule(getApplication()) }
        }
    }

    fun setWaterRemindersEnabled(enabled: Boolean) {
        val current = _state.value
        if (current.waterSettings.enabled == enabled) return
        applyState(current.copy(waterSettings = current.waterSettings.copy(enabled = enabled)))
        val app = getApplication<Application>()
        runCatching {
            if (enabled) {
                WaterReminderScheduler.reschedule(app)
            } else {
                WaterReminderScheduler.cancel(app)
                WaterNotifications.cancel(app)
            }
        }
    }

    fun setWaterGoal(glasses: Int) {
        updateWaterSettings { it.copy(goalGlasses = glasses.coerceIn(WaterLogic.GOAL_RANGE)) }
    }

    fun setWaterGlassMl(ml: Int) {
        val snapped = ((ml / WaterLogic.GLASS_ML_STEP) * WaterLogic.GLASS_ML_STEP)
            .coerceIn(WaterLogic.GLASS_ML_RANGE)
        updateWaterSettings { it.copy(glassMl = snapped) }
    }

    fun setWaterStartHour(hour: Int) {
        updateWaterSettings { it.copy(startHour = hour.coerceIn(WaterLogic.START_HOUR_RANGE)) }
    }

    fun setWaterEndHour(hour: Int) {
        updateWaterSettings { it.copy(endHour = hour.coerceIn(WaterLogic.END_HOUR_RANGE)) }
    }

    private fun updateWaterSettings(transform: (WaterSettings) -> WaterSettings) {
        val current = _state.value
        val updated = WaterLogic.sanitizeSettings(transform(current.waterSettings))
        if (updated == current.waterSettings) return
        applyState(current.copy(waterSettings = updated))
        if (updated.enabled) {
            runCatching { WaterReminderScheduler.reschedule(getApplication()) }
        }
    }

    // endregion

    fun addTask(title: String) {
        val clean = title.trim().take(80)
        if (clean.isEmpty()) return
        val current = _state.value
        if (current.tasks.size >= StudyStore.MAX_TASKS) return
        val nextId = (current.tasks.maxOfOrNull { it.id } ?: 0L) + 1L
        val task = TaskItem(id = nextId, title = clean)
        applyState(
            current.copy(
                tasks = current.tasks + task,
                activeTaskId = current.activeTaskId ?: nextId
            )
        )
    }

    fun selectTask(id: Long?) {
        val current = _state.value
        val validId = id?.takeIf { candidate ->
            current.tasks.any { it.id == candidate && !it.done }
        }
        applyState(current.copy(activeTaskId = validId))
    }

    fun toggleTask(id: Long) {
        val current = _state.value
        val tasks = current.tasks.map { task ->
            if (task.id == id) task.copy(done = !task.done) else task
        }
        val toggled = tasks.firstOrNull { it.id == id } ?: return
        val activeTaskId = if (toggled.done && current.activeTaskId == id) null else current.activeTaskId
        applyState(current.copy(tasks = tasks, activeTaskId = activeTaskId))
    }

    fun deleteTask(id: Long) {
        val current = _state.value
        applyState(
            current.copy(
                tasks = current.tasks.filterNot { it.id == id },
                activeTaskId = if (current.activeTaskId == id) null else current.activeTaskId
            )
        )
    }

    fun resetAll() {
        val app = getApplication<Application>()
        store.clear()
        reelUsageStore.clear()
        runCatching { WaterReminderScheduler.cancel(app) }
        runCatching { WaterNotifications.cancel(app) }
        StillDnd.restore(app)
        applyState(AppState())
        _events.tryEmit("All data cleared.")
    }

    fun exportBackup(uri: Uri) {
        val saved = runCatching {
            val snapshot = _state.value.copy(reelUsage = reelUsageStore.load())
            val json = store.encodeBackup(snapshot)
            val resolver = getApplication<Application>().contentResolver
            resolver.openOutputStream(uri)?.use { stream ->
                stream.write(json.toByteArray(Charsets.UTF_8))
                stream.flush()
                true
            } ?: false
        }.getOrDefault(false)
        _events.tryEmit(if (saved) "Backup saved." else "Could not save the backup.")
    }

    fun importBackup(uri: Uri) {
        val raw = runCatching {
            val resolver = getApplication<Application>().contentResolver
            resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                val buffer = CharArray(MAX_BACKUP_CHARS + 1)
                var total = 0
                while (total <= MAX_BACKUP_CHARS) {
                    val read = reader.read(buffer, total, buffer.size - total)
                    if (read < 0) break
                    total += read
                    if (total > MAX_BACKUP_CHARS) break
                }
                if (total > MAX_BACKUP_CHARS) null else String(buffer, 0, total)
            }
        }.getOrNull()

        if (raw == null) {
            _events.tryEmit("Could not read that file.")
            return
        }
        val imported = store.decodeBackup(raw)
        if (imported == null) {
            _events.tryEmit("That file is not a Still backup.")
            return
        }

        val now = System.currentTimeMillis()
        val todayKey = WaterLogic.todayKey(now, ZoneId.systemDefault())
        val activeTaskId = imported.activeTaskId?.takeIf { id ->
            imported.tasks.any { it.id == id && !it.done }
        }
        val reelUsage = BlockLogic.normalizeReelUsage(
            imported.reelUsage,
            BlockLogic.dayKey(now, ZoneId.systemDefault())
        )
        val waterLog = if (imported.waterLog.day == todayKey) {
            imported.waterLog
        } else {
            WaterLog(day = todayKey, glasses = 0, lastDrinkAt = null)
        }
        val cleaned = imported.copy(
            activeTaskId = activeTaskId,
            sessions = imported.sessions.takeLast(StudyStore.MAX_SESSIONS),
            tasks = imported.tasks.takeLast(StudyStore.MAX_TASKS),
            reelUsage = reelUsage,
            waterLog = waterLog,
            timer = TimerState()
        )
        reelUsageStore.save(reelUsage)
        applyState(cleaned.copy(timer = idleTimer(TimerMode.FOCUS, cleaned)))
        runCatching { WaterReminderScheduler.reschedule(getApplication()) }
        _events.tryEmit("Backup imported.")
    }

    private fun tick() {
        val current = _state.value
        val timer = current.timer
        if (timer.status != TimerStatus.RUNNING) return
        val endAt = timer.endAtElapsed ?: return
        val now = SystemClock.elapsedRealtime()
        val remaining = endAt - now
        if (remaining <= 0L) {
            finishTimer(now)
        } else {
            _state.value = current.copy(timer = timer.copy(remainingMillis = remaining))
            val second = displayedSeconds(remaining)
            if (second != lastSavedSecond) {
                lastSavedSecond = second
                store.save(_state.value)
            }
        }
    }

    private fun pauseTimer(now: Long) {
        val current = _state.value
        val timer = current.timer
        val endAt = timer.endAtElapsed
        if (endAt == null) {
            applyState(current.copy(timer = timer.copy(status = TimerStatus.PAUSED, endAtElapsed = null)))
            return
        }
        val remaining = endAt - now
        if (remaining <= 0L) {
            finishTimer(now)
        } else {
            applyState(
                current.copy(
                    timer = timer.copy(
                        status = TimerStatus.PAUSED,
                        remainingMillis = remaining,
                        endAtElapsed = null
                    )
                )
            )
        }
    }

    private fun finishTimer(nowElapsed: Long) {
        val current = _state.value
        val timer = current.timer
        val settings = current.settings
        var sessions = current.sessions
        var completedToday = 0

        if (timer.mode == TimerMode.FOCUS) {
            val minutes = (timer.totalMillis / 60_000L).toInt().coerceAtLeast(1)
            val nextId = (sessions.maxOfOrNull { it.id } ?: 0L) + 1L
            sessions = (sessions + FocusSession(
                id = nextId,
                completedAt = System.currentTimeMillis(),
                minutes = minutes,
                tag = current.focusTag
            )).takeLast(MAX_SESSIONS)
            completedToday = StudyLogic.sessionsOn(
                sessions,
                LocalDate.now(),
                ZoneId.systemDefault()
            )
        }

        val nextMode = StudyLogic.nextModeAfter(timer.mode, completedToday)
        val autoStart = settings.autoStartNext
        val newTimer = if (autoStart) {
            runningTimer(nextMode, settings.durationMinutes(nextMode), nowElapsed)
        } else {
            timer.copy(
                status = TimerStatus.COMPLETED,
                remainingMillis = 0L,
                endAtElapsed = null
            )
        }

        applyState(current.copy(sessions = sessions, timer = newTimer))
        playChime()

        val message = when {
            timer.mode == TimerMode.FOCUS && autoStart ->
                "Focus complete. ${nextMode.displayName} started."
            timer.mode == TimerMode.FOCUS -> {
                val breakName = if (nextMode == TimerMode.LONG_BREAK) "long break" else "short break"
                "Focus complete. ${settings.durationMinutes(nextMode)} min $breakName next."
            }
            autoStart -> "Break complete. Focus started."
            else -> "Break complete. Ready when you are."
        }
        _events.tryEmit(message)
    }

    private fun startNextSession() {
        val current = _state.value
        val timer = current.timer
        if (timer.status != TimerStatus.COMPLETED) return
        val completedToday = StudyLogic.sessionsOn(
            current.sessions,
            LocalDate.now(),
            ZoneId.systemDefault()
        )
        val nextMode = StudyLogic.nextModeAfter(timer.mode, completedToday)
        val total = current.settings.durationMinutes(nextMode)
        applyState(
            current.copy(
                timer = runningTimer(nextMode, total, SystemClock.elapsedRealtime())
            )
        )
    }

    private fun updateDuration(mode: TimerMode, minutes: Int) {
        val current = _state.value
        if (current.timer.status == TimerStatus.RUNNING) return
        val updatedSettings = when (mode) {
            TimerMode.FOCUS -> current.settings.copy(focusMinutes = minutes.coerceIn(15, 90))
            TimerMode.SHORT_BREAK -> current.settings.copy(shortBreakMinutes = minutes.coerceIn(3, 15))
            TimerMode.LONG_BREAK -> current.settings.copy(longBreakMinutes = minutes.coerceIn(10, 30))
        }
        val next = if (current.timer.mode == mode) {
            current.copy(
                settings = updatedSettings,
                timer = idleTimer(mode, current.copy(settings = updatedSettings))
            )
        } else {
            current.copy(settings = updatedSettings)
        }
        applyState(next)
    }

    private fun idleTimer(mode: TimerMode, state: AppState): TimerState {
        val total = state.settings.durationMinutes(mode) * 60_000L
        return TimerState(
            mode = mode,
            status = TimerStatus.IDLE,
            totalMillis = total,
            remainingMillis = total,
            endAtElapsed = null
        )
    }

    private fun runningTimer(mode: TimerMode, minutes: Int, nowElapsed: Long): TimerState {
        val total = minutes.coerceAtLeast(1) * 60_000L
        return TimerState(
            mode = mode,
            status = TimerStatus.RUNNING,
            totalMillis = total,
            remainingMillis = total,
            endAtElapsed = nowElapsed + total
        )
    }

    private fun applyState(newState: AppState) {
        _state.value = newState
        lastSavedSecond = displayedSeconds(newState.timer.remainingMillis)
        store.save(newState)
        syncDnd(newState)
    }

    private fun syncDnd(state: AppState) {
        runCatching {
            val active = BlockLogic.isFocusActive(state, SystemClock.elapsedRealtime())
            StillDnd.sync(getApplication(), active)
        }
    }

    private fun playChime() {
        if (!_state.value.settings.chimeEnabled) return
        val tone = runCatching {
            ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
        }.getOrNull() ?: return
        runCatching { tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 380) }
        viewModelScope.launch {
            delay(1_000L)
            runCatching { tone.release() }
        }
    }

    private fun restoreState(): AppState {
        val loaded = store.load() ?: return AppState()
        val timer = loaded.timer
        if (timer.status != TimerStatus.RUNNING) return loaded

        val nowElapsed = SystemClock.elapsedRealtime()
        val endAt = timer.endAtElapsed
            ?: return loaded.copy(timer = timer.copy(status = TimerStatus.PAUSED, endAtElapsed = null))
        val remaining = endAt - nowElapsed

        val restored = when {
            remaining > timer.totalMillis + 2_000L -> {
                loaded.copy(
                    timer = timer.copy(
                        status = TimerStatus.IDLE,
                        remainingMillis = timer.totalMillis,
                        endAtElapsed = null
                    )
                )
            }
            remaining <= 0L -> {
                var sessions = loaded.sessions
                if (timer.mode == TimerMode.FOCUS) {
                    val overdue = (-remaining).coerceIn(0L, timer.totalMillis)
                    val nextId = (sessions.maxOfOrNull { it.id } ?: 0L) + 1L
                    sessions = (sessions + FocusSession(
                        id = nextId,
                        completedAt = System.currentTimeMillis() - overdue,
                        minutes = (timer.totalMillis / 60_000L).toInt().coerceAtLeast(1),
                        tag = loaded.focusTag
                    )).takeLast(MAX_SESSIONS)
                }
                loaded.copy(
                    sessions = sessions,
                    timer = timer.copy(
                        status = TimerStatus.COMPLETED,
                        remainingMillis = 0L,
                        endAtElapsed = null
                    )
                )
            }
            else -> loaded.copy(timer = timer.copy(remainingMillis = remaining))
        }

        if (restored != loaded) store.save(restored)
        return restored
    }

    private fun displayedSeconds(millis: Long): Long =
        (millis.coerceAtLeast(0L) + 999L) / 1000L

    private companion object {
        const val MAX_SESSIONS = 400
        const val MAX_BACKUP_CHARS = 1_000_000
        const val STRICT_LOCKED_MESSAGE = "Strict mode is on. Finish this focus session."
    }
}
