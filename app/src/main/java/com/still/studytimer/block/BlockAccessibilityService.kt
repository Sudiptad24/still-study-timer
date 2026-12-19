package com.still.studytimer.block

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import com.still.studytimer.MainActivity
import com.still.studytimer.R
import com.still.studytimer.data.AppState
import com.still.studytimer.data.ReelDayUsage
import com.still.studytimer.data.ReelUsageStore
import com.still.studytimer.data.ReelsLimitMode
import com.still.studytimer.data.StudyStore
import com.still.studytimer.domain.BlockLogic
import java.util.Locale

/**
 * Watches which app is in front. It shows a full-screen block window over apps
 * that are not allowed during focus, apps over their daily limit, and
 * Reels/Shorts once today's reel limit is used up.
 */
class BlockAccessibilityService : AccessibilityService() {

    private enum class BlockReason { FOCUS, DAILY_LIMIT, REELS }

    private lateinit var store: StudyStore
    private lateinit var reelStore: ReelUsageStore
    private val mainHandler = Handler(Looper.getMainLooper())
    private val ignorePackages = mutableSetOf<String>()
    private val windowManager: WindowManager by lazy {
        getSystemService(WindowManager::class.java)
    }

    private var overlayView: View? = null
    private var overlayReason: BlockReason? = null
    private var overlayPackage: String? = null
    private var currentPackage: String = ""

    private var cachedState: AppState? = null
    private var cachedAt = 0L

    private var reelVisible = false
    private var lastReelCheckAt = 0L
    private var lastReelCountAt = 0L
    private var lastReelTickAt = 0L
    private var reelTimeCarryMs = 0L
    private var lastHomeFallbackAt = 0L

    private var usageCachePackage: String? = null
    private var usageCacheAt = 0L
    private var usageCacheMillis = 0L

    private val recheckRunnable = Runnable { evaluateCurrentPackage(force = false) }

    override fun onServiceConnected() {
        super.onServiceConnected()
        store = StudyStore(this)
        reelStore = ReelUsageStore(this)
        ignorePackages.clear()
        runCatching {
            val imm = getSystemService(InputMethodManager::class.java)
            imm?.enabledInputMethodList?.forEach { info -> ignorePackages.add(info.packageName) }
            val defaultIme = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            defaultIme?.substringBefore('/')?.takeIf { it.isNotBlank() }?.let { ignorePackages.add(it) }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        val type = event.eventType

        if (pkg == packageName) {
            // Our own app or our overlay window. Only the main screen clears the block.
            if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
                event.className?.toString()?.contains("MainActivity") == true
            ) {
                currentPackage = pkg
                hideOverlay()
                mainHandler.removeCallbacks(recheckRunnable)
            }
            return
        }
        if (pkg in ignorePackages) return

        when (type) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> handleWindowState(pkg, event.className?.toString())
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                if (pkg == currentPackage) {
                    val now = SystemClock.elapsedRealtime()
                    val state = loadState(force = false)
                    if (state.reels.enabled && BlockLogic.isReelApp(pkg) && now - lastReelCheckAt >= REEL_CHECK_GAP_MS) {
                        lastReelCheckAt = now
                        evaluateCurrentPackage(force = false)
                    }
                }
            }
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                if (pkg == currentPackage) countReelSwipe()
            }
        }
    }

    override fun onInterrupt() {
        // Not used.
    }

    override fun onUnbind(intent: Intent?): Boolean {
        hideOverlay()
        mainHandler.removeCallbacks(recheckRunnable)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        hideOverlay()
        mainHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    private fun handleWindowState(pkg: String, className: String?) {
        if (pkg != currentPackage) {
            reelVisible = false
            lastReelTickAt = 0L
            reelTimeCarryMs = 0L
            currentPackage = pkg
        }
        if (className != null && className.contains("Keyguard")) {
            // Lock screen: do not block on top of it.
            hideOverlay()
            return
        }
        evaluateCurrentPackage(force = true)
    }

    private fun evaluateCurrentPackage(force: Boolean) {
        val pkg = currentPackage
        if (pkg.isEmpty() || pkg == packageName) return
        val nowElapsed = SystemClock.elapsedRealtime()
        val state = loadState(force)

        // Keep Do Not Disturb honest even if the app process was restarted.
        StillDnd.sync(this, BlockLogic.isFocusActive(state, nowElapsed))

        var reason: BlockReason? = null
        var isMonitored = false
        val focusActive = BlockLogic.isFocusActive(state, nowElapsed)

        if (BlockLogic.isFocusBlocked(pkg, state, packageName, nowElapsed)) {
            reason = BlockReason.FOCUS
            isMonitored = true
        }

        if (reason == null && BlockLogic.isLimitedByPolicy(pkg, state)) {
            isMonitored = true
            if (UsageStatsHelper.hasUsageAccess(this)) {
                val used = usageTodayMillis(pkg)
                if (BlockLogic.shouldBlockForDailyLimit(pkg, state, used)) {
                    reason = BlockReason.DAILY_LIMIT
                }
            }
        }

        if (state.reels.enabled && BlockLogic.isReelApp(pkg)) {
            isMonitored = true
            val detected = detectReelScreen(pkg)
            if (detected != null) {
                if (detected) {
                    val usage = reelStore.load()
                    val reachedBefore = BlockLogic.reelLimitReached(
                        state.reels.mode, usage.count, usage.seconds, state.reels
                    )
                    if (reachedBefore) {
                        if (reason == null) reason = BlockReason.REELS
                        reelVisible = true
                    } else {
                        if (reason == null) {
                            val updated = trackReels(usage, state.reels.mode, newEntry = !reelVisible, nowElapsed)
                            if (BlockLogic.reelLimitReached(
                                    state.reels.mode, updated.count, updated.seconds, state.reels
                                )
                            ) {
                                reason = BlockReason.REELS
                            }
                        }
                        reelVisible = true
                    }
                } else {
                    reelVisible = false
                }
            } else if (reason == null && overlayPackage == pkg && overlayReason == BlockReason.REELS) {
                // Our block window covers the app, so the screen cannot be inspected.
                // Keep the block while today's reel limit is still reached.
                val usage = reelStore.load()
                if (BlockLogic.reelLimitReached(state.reels.mode, usage.count, usage.seconds, state.reels)) {
                    reason = BlockReason.REELS
                }
            }
        } else {
            reelVisible = false
            lastReelTickAt = 0L
            reelTimeCarryMs = 0L
        }

        if (reason != null) {
            showOverlay(reason, pkg, state)
        } else {
            hideOverlay()
        }

        if (reason != null || focusActive || isMonitored) {
            mainHandler.removeCallbacks(recheckRunnable)
            mainHandler.postDelayed(recheckRunnable, recheckDelay(reason))
        } else {
            mainHandler.removeCallbacks(recheckRunnable)
        }
    }

    private fun recheckDelay(reason: BlockReason?): Long = when (reason) {
        BlockReason.REELS -> 1500L
        else -> 1000L
    }

    private fun loadState(force: Boolean): AppState {
        val now = SystemClock.elapsedRealtime()
        val cached = cachedState
        if (!force && cached != null && now - cachedAt < STATE_TTL_MS) return cached
        val loaded = runCatching { store.load() }.getOrNull() ?: AppState()
        cachedState = loaded
        cachedAt = now
        return loaded
    }

    private fun usageTodayMillis(pkg: String): Long {
        val nowWall = System.currentTimeMillis()
        if (pkg == usageCachePackage && nowWall - usageCacheAt < USAGE_CACHE_MS) return usageCacheMillis
        val millis = UsageStatsHelper.foregroundMillisToday(this, pkg, nowWall)
        usageCachePackage = pkg
        usageCacheAt = nowWall
        usageCacheMillis = millis
        return millis
    }

    private fun trackReels(
        usage: ReelDayUsage,
        mode: ReelsLimitMode,
        newEntry: Boolean,
        nowElapsed: Long
    ): ReelDayUsage {
        var count = usage.count
        var seconds = usage.seconds
        var changed = false
        when (mode) {
            ReelsLimitMode.COUNT -> {
                if (newEntry && nowElapsed - lastReelCountAt >= REEL_OPEN_COOLDOWN_MS) {
                    count += 1
                    lastReelCountAt = nowElapsed
                    changed = true
                }
            }
            ReelsLimitMode.TIME -> {
                if (!newEntry && lastReelTickAt > 0L) {
                    val deltaMs = (nowElapsed - lastReelTickAt).coerceIn(0L, 3_000L)
                    reelTimeCarryMs += deltaMs
                    val wholeSeconds = (reelTimeCarryMs / 1000L).toInt()
                    if (wholeSeconds > 0) {
                        reelTimeCarryMs -= wholeSeconds * 1000L
                        seconds += wholeSeconds
                        changed = true
                    }
                }
                lastReelTickAt = nowElapsed
            }
        }
        if (!changed) return usage
        val updated = usage.copy(
            count = count.coerceIn(0, 100_000),
            seconds = seconds.coerceIn(0, 86_400)
        )
        reelStore.save(updated)
        return updated
    }

    private fun countReelSwipe() {
        val state = loadState(force = false)
        if (!state.reels.enabled || state.reels.mode != ReelsLimitMode.COUNT) return
        if (!BlockLogic.isReelApp(currentPackage) || !reelVisible) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastReelCountAt < REEL_SWIPE_COOLDOWN_MS) return
        val usage = reelStore.load()
        if (BlockLogic.reelLimitReached(ReelsLimitMode.COUNT, usage.count, usage.seconds, state.reels)) return
        val updated = usage.copy(count = (usage.count + 1).coerceAtMost(100_000))
        reelStore.save(updated)
        lastReelCountAt = now
        evaluateCurrentPackage(force = false)
    }

    /** Returns true when a reels/shorts screen is visible, false when not, null when our overlay is on top. */
    private fun detectReelScreen(pkg: String): Boolean? {
        if (BlockLogic.isFullReelsApp(pkg)) return true
        val root = rootInActiveWindow ?: return null
        if (root.packageName?.toString() != pkg) return null
        var visited = 0
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty() && visited < MAX_TREE_NODES) {
            val node = queue.removeFirst()
            visited += 1
            val id = node.viewIdResourceName
            if (id != null) {
                val name = id.substringAfterLast('/').lowercase(Locale.US)
                if (REEL_ID_MARKERS.any { marker -> name.contains(marker) }) return true
            }
            val children = node.childCount
            for (i in 0 until children) {
                val child = runCatching { node.getChild(i) }.getOrNull() ?: continue
                queue.add(child)
            }
        }
        return false
    }

    private fun showOverlay(reason: BlockReason, pkg: String, state: AppState) {
        if (overlayView != null && overlayReason == reason && overlayPackage == pkg) {
            if (overlayView?.isAttachedToWindow == true) return
            overlayView = null
        }
        if (!Settings.canDrawOverlays(this)) {
            // No overlay permission: send the user home instead, but never in a fast loop.
            val now = SystemClock.elapsedRealtime()
            if (now - lastHomeFallbackAt > 800L) {
                lastHomeFallbackAt = now
                runCatching { performGlobalAction(GLOBAL_ACTION_HOME) }
            }
            return
        }
        val view = ensureOverlayView() ?: return
        bindOverlay(view, reason, pkg, state)
        overlayReason = reason
        overlayPackage = pkg
    }

    private fun ensureOverlayView(): View? {
        overlayView?.let { return it }
        val view = runCatching {
            LayoutInflater.from(this).inflate(R.layout.overlay_block, null)
        }.getOrNull() ?: return null
        view.findViewById<View>(R.id.block_home).setOnClickListener {
            hideOverlay()
            runCatching { performGlobalAction(GLOBAL_ACTION_HOME) }
        }
        view.findViewById<View>(R.id.block_open).setOnClickListener {
            hideOverlay()
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                )
            }
            runCatching { startActivity(intent) }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        val added = runCatching {
            windowManager.addView(view, params)
            true
        }.getOrDefault(false)
        if (!added) return null
        overlayView = view
        return view
    }

    private fun bindOverlay(view: View, reason: BlockReason, pkg: String, state: AppState) {
        val kicker = view.findViewById<TextView>(R.id.block_kicker)
        val title = view.findViewById<TextView>(R.id.block_title)
        val message = view.findViewById<TextView>(R.id.block_message)
        when (reason) {
            BlockReason.FOCUS -> {
                kicker.text = "FOCUS SHIELD"
                title.text = "Focus is on."
                message.text = "Other apps are locked while this focus session runs. Your allowed apps still work."
            }
            BlockReason.DAILY_LIMIT -> {
                kicker.text = "DAILY LIMIT"
                title.text = "That's enough for today."
                message.text = "${appLabel(pkg)} reached today's limit of ${state.blocker.dailyLimitMinutes} min. It unlocks again tomorrow."
            }
            BlockReason.REELS -> {
                kicker.text = "REELS BLOCKER"
                title.text = "Reels are done for today."
                message.text = when (state.reels.mode) {
                    ReelsLimitMode.COUNT -> {
                        val limit = state.reels.dailyCount
                        "You reached today's limit of $limit ${if (limit == 1) "reel" else "reels"}. It resets tomorrow."
                    }
                    ReelsLimitMode.TIME -> {
                        val limit = state.reels.dailyMinutes
                        "You reached today's limit of $limit ${if (limit == 1) "minute" else "minutes"} of reels. It resets tomorrow."
                    }
                }
            }
        }
    }

    private fun hideOverlay() {
        val view = overlayView ?: return
        runCatching { windowManager.removeViewImmediate(view) }
        overlayView = null
        overlayReason = null
        overlayPackage = null
    }

    private fun appLabel(pkg: String): String = runCatching {
        val info = packageManager.getApplicationInfo(pkg, 0)
        packageManager.getApplicationLabel(info).toString()
    }.getOrDefault(pkg)

    private companion object {
        const val STATE_TTL_MS = 800L
        const val USAGE_CACHE_MS = 4000L
        const val REEL_CHECK_GAP_MS = 500L
        const val REEL_OPEN_COOLDOWN_MS = 8000L
        const val REEL_SWIPE_COOLDOWN_MS = 1600L
        const val MAX_TREE_NODES = 300

        val REEL_ID_MARKERS = listOf(
            "reel_recycler",
            "reel_player",
            "reel_watch",
            "reel_viewer",
            "reels_viewer",
            "reels_player",
            "clips_viewer",
            "shorts_player"
        )
    }
}
