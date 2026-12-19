package com.still.studytimer.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.still.studytimer.TimerViewModel
import com.still.studytimer.ui.theme.Forest
import com.still.studytimer.ui.theme.Ink
import com.still.studytimer.ui.theme.InkMuted
import com.still.studytimer.ui.theme.Lime
import com.still.studytimer.ui.theme.Line
import com.still.studytimer.ui.theme.Manrope
import com.still.studytimer.ui.theme.Parchment
import com.still.studytimer.ui.theme.StillTheme
import com.still.studytimer.ui.theme.SurfaceWarm
import com.still.studytimer.ui.theme.WhiteWarm
import com.still.studytimer.water.WaterNotifications

internal enum class AppTab(val label: String, val icon: ImageVector) {
    FOCUS("Focus", StillIcons.Timer),
    WATER("Water", StillIcons.WaterDrop),
    RHYTHM("Rhythm", StillIcons.BarChart),
    SETTINGS("Settings", StillIcons.Tune)
}

private const val PAGE_APP_BLOCKER = "app_blocker"
private const val PAGE_REELS_BLOCKER = "reels_blocker"

@Composable
fun StudyApp(viewModel: TimerViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var tab by rememberSaveable { mutableStateOf(AppTab.FOCUS) }
    var settingsPage by rememberSaveable { mutableStateOf("") }
    val tabRequest by viewModel.tabRequest.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    LaunchedEffect(tabRequest) {
        if (tabRequest == WaterNotifications.TAB_WATER) {
            tab = AppTab.WATER
            settingsPage = ""
        }
        if (tabRequest != null) viewModel.clearTabRequest()
    }

    BackHandler(enabled = tab != AppTab.FOCUS || settingsPage.isNotEmpty()) {
        if (settingsPage.isNotEmpty()) {
            settingsPage = ""
        } else {
            tab = AppTab.FOCUS
        }
    }

    StillTheme {
        Scaffold(
            containerColor = Parchment,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    StillSnackbar(message = data.visuals.message)
                }
            },
            bottomBar = {
                StillBottomBar(
                    current = tab,
                    onSelect = { selected ->
                        tab = selected
                        settingsPage = ""
                    }
                )
            }
        ) { innerPadding ->
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    fadeIn(tween(200)) togetherWith fadeOut(tween(130))
                },
                label = "tabContent",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
            ) { target ->
                when (target) {
                    AppTab.FOCUS -> FocusScreen(
                        state = state,
                        onToggleStartPause = viewModel::toggleStartPause,
                        onReset = viewModel::resetTimer,
                        onSelectMode = viewModel::selectMode,
                        onSelectPreset = viewModel::selectFocusPreset,
                        onAddTask = viewModel::addTask,
                        onToggleTask = viewModel::toggleTask,
                        onDeleteTask = viewModel::deleteTask,
                        onSelectTask = viewModel::selectTask,
                        onSelectTag = viewModel::selectFocusTag
                    )
                    AppTab.WATER -> WaterScreen(
                        state = state,
                        onAddGlass = viewModel::addWaterGlass,
                        onRemoveGlass = viewModel::removeWaterGlass,
                        onRemindersEnabled = viewModel::setWaterRemindersEnabled,
                        onGoal = viewModel::setWaterGoal,
                        onGlassMl = viewModel::setWaterGlassMl,
                        onStartHour = viewModel::setWaterStartHour,
                        onEndHour = viewModel::setWaterEndHour
                    )
                    AppTab.RHYTHM -> StatsScreen(
                        state = state,
                        onGoFocus = { tab = AppTab.FOCUS }
                    )
                    AppTab.SETTINGS -> when (settingsPage) {
                        PAGE_APP_BLOCKER -> AppBlockerScreen(
                            state = state,
                            onBack = { settingsPage = "" },
                            onBlockerEnabled = viewModel::setBlockerEnabled,
                            onFocusShield = viewModel::setFocusShield,
                            onDailyLimitEnabled = viewModel::setDailyLimitEnabled,
                            onDailyLimitMinutes = viewModel::setDailyLimitMinutes,
                            onSetAllowedApps = viewModel::setAllowedApps,
                            onSetLimitedApps = viewModel::setLimitedApps
                        )
                        PAGE_REELS_BLOCKER -> ReelsBlockerScreen(
                            state = state,
                            onBack = { settingsPage = "" },
                            onReelsEnabled = viewModel::setReelsEnabled,
                            onReelsMode = viewModel::setReelsMode,
                            onReelsDailyCount = viewModel::setReelsDailyCount,
                            onReelsDailyMinutes = viewModel::setReelsDailyMinutes
                        )
                        else -> SettingsScreen(
                            state = state,
                            onFocusMinutes = viewModel::setFocusMinutes,
                            onShortBreakMinutes = viewModel::setShortBreakMinutes,
                            onLongBreakMinutes = viewModel::setLongBreakMinutes,
                            onDailyGoal = viewModel::setDailyGoal,
                            onAutoStartNext = viewModel::setAutoStartNext,
                            onChimeEnabled = viewModel::setChimeEnabled,
                            onStrictMode = viewModel::setStrictMode,
                            onExportBackup = viewModel::exportBackup,
                            onImportBackup = viewModel::importBackup,
                            onOpenAppBlocker = { settingsPage = PAGE_APP_BLOCKER },
                            onOpenReelsBlocker = { settingsPage = PAGE_REELS_BLOCKER },
                            onResetAll = viewModel::resetAll
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StillSnackbar(message: String) {
    Surface(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(50),
        color = Ink,
        contentColor = WhiteWarm,
        shadowElevation = 8.dp
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            style = TextStyle(
                fontFamily = Manrope,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                lineHeight = 18.sp
            ),
            color = WhiteWarm
        )
    }
}

@Composable
internal fun StillBottomBar(current: AppTab, onSelect: (AppTab) -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 10.dp)
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = Ink.copy(alpha = 0.10f),
                spotColor = Ink.copy(alpha = 0.18f)
            ),
        shape = RoundedCornerShape(28.dp),
        color = SurfaceWarm,
        border = BorderStroke(1.dp, Line)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp)
                .height(54.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { item ->
                val selected = item == current
                Row(
                    modifier = Modifier
                        .weight(if (selected) 1.28f else 1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (selected) Forest else Color.Transparent)
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            onClick = { onSelect(item) }
                        )
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = if (selected) null else item.label,
                        tint = if (selected) Lime else InkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                    if (selected) {
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = item.label,
                            style = TextStyle(
                                fontFamily = Manrope,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                lineHeight = 16.sp
                            ),
                            color = WhiteWarm,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
