package com.still.studytimer.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.still.studytimer.data.AppState
import com.still.studytimer.data.ReelsLimitMode
import com.still.studytimer.data.TimerStatus
import com.still.studytimer.ui.theme.Coral
import com.still.studytimer.ui.theme.CoralSoft
import com.still.studytimer.ui.theme.Forest
import com.still.studytimer.ui.theme.ForestDeep
import com.still.studytimer.ui.theme.Fraunces
import com.still.studytimer.ui.theme.Ink
import com.still.studytimer.ui.theme.InkMuted
import com.still.studytimer.ui.theme.Lime
import com.still.studytimer.ui.theme.Line
import com.still.studytimer.ui.theme.Manrope
import com.still.studytimer.ui.theme.Parchment
import com.still.studytimer.ui.theme.ParchmentDeep
import com.still.studytimer.ui.theme.Peach
import com.still.studytimer.ui.theme.SurfaceWarm
import com.still.studytimer.ui.theme.WhiteWarm
import java.time.LocalDate

@Composable
fun SettingsScreen(
    state: AppState,
    onFocusMinutes: (Int) -> Unit,
    onShortBreakMinutes: (Int) -> Unit,
    onLongBreakMinutes: (Int) -> Unit,
    onDailyGoal: (Int) -> Unit,
    onAutoStartNext: (Boolean) -> Unit,
    onChimeEnabled: (Boolean) -> Unit,
    onStrictMode: (Boolean) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onOpenAppBlocker: () -> Unit,
    onOpenReelsBlocker: () -> Unit,
    onResetAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val running = state.timer.status == TimerStatus.RUNNING
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingImportUri = uri
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "header") {
            Column {
                Text(
                    text = "Make it yours.",
                    style = TextStyle(
                        fontFamily = Fraunces,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 34.sp,
                        lineHeight = 38.sp,
                        letterSpacing = (-0.5).sp
                    ),
                    color = Ink
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Shape a study rhythm that fits your day.",
                    style = TextStyle(
                        fontFamily = Manrope,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    ),
                    color = InkMuted
                )
            }
        }

        item(key = "timer") {
            Column {
                Kicker("TIMER")
                Spacer(Modifier.height(10.dp))
                WarmCard(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 2.dp)) {
                    StepperRow(
                        title = "Focus length",
                        description = "Your deep work block",
                        value = state.settings.focusMinutes,
                        valueText = "${state.settings.focusMinutes}m",
                        range = 15..90,
                        step = 5,
                        enabled = !running,
                        onChange = onFocusMinutes
                    )
                    SettingsDivider()
                    StepperRow(
                        title = "Short break",
                        description = "A quick reset between blocks",
                        value = state.settings.shortBreakMinutes,
                        valueText = "${state.settings.shortBreakMinutes}m",
                        range = 3..15,
                        step = 1,
                        enabled = !running,
                        onChange = onShortBreakMinutes
                    )
                    SettingsDivider()
                    StepperRow(
                        title = "Long break",
                        description = "After the 4th focus session each day",
                        value = state.settings.longBreakMinutes,
                        valueText = "${state.settings.longBreakMinutes}m",
                        range = 10..30,
                        step = 5,
                        enabled = !running,
                        onChange = onLongBreakMinutes
                    )
                }
            }
        }

        item(key = "habits") {
            Column {
                Kicker("HABITS")
                Spacer(Modifier.height(10.dp))
                WarmCard(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 2.dp)) {
                    StepperRow(
                        title = "Daily goal",
                        description = "Focus sessions each day",
                        value = state.settings.dailyGoalSessions,
                        valueText = state.settings.dailyGoalSessions.toString(),
                        range = 2..8,
                        step = 1,
                        enabled = true,
                        onChange = onDailyGoal
                    )
                    SettingsDivider()
                    ToggleRow(
                        title = "Auto-start next session",
                        description = "Move from focus to break, and back, without a tap.",
                        checked = state.settings.autoStartNext,
                        onCheckedChange = onAutoStartNext
                    )
                    SettingsDivider()
                    ToggleRow(
                        title = "Completion chime",
                        description = "Play a soft chime when a session ends.",
                        checked = state.settings.chimeEnabled,
                        onCheckedChange = onChimeEnabled
                    )
                    SettingsDivider()
                    ToggleRow(
                        title = "Strict mode",
                        description = "No pause or reset during a focus session.",
                        checked = state.settings.strictMode,
                        enabled = !running,
                        onCheckedChange = onStrictMode
                    )
                }
            }
        }

        item(key = "protection") {
            val blocker = state.blocker
            val blockerSummary = when {
                !blocker.enabled -> "Off"
                else -> buildList {
                    if (blocker.focusShield) add("Focus shield on")
                    if (blocker.dailyLimitEnabled) add("Daily limit ${blocker.dailyLimitMinutes} min")
                    if (isEmpty()) add("On")
                }.joinToString(" · ")
            }
            val reels = state.reels
            val reelsSummary = when {
                !reels.enabled -> "Off"
                reels.mode == ReelsLimitMode.COUNT -> "${reels.dailyCount} reels a day"
                else -> "${reels.dailyMinutes} min of reels a day"
            }
            Column {
                Kicker("PROTECTION")
                Spacer(Modifier.height(10.dp))
                WarmCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 2.dp)) {
                    DataRow(
                        icon = StillIcons.Shield,
                        iconTint = Forest,
                        iconBackground = Lime.copy(alpha = 0.35f),
                        title = "App blocker",
                        description = blockerSummary,
                        onClick = onOpenAppBlocker
                    )
                    SettingsDivider()
                    DataRow(
                        icon = StillIcons.Reels,
                        iconTint = Forest,
                        iconBackground = Peach.copy(alpha = 0.5f),
                        title = "Reels & Shorts blocker",
                        description = reelsSummary,
                        onClick = onOpenReelsBlocker
                    )
                }
            }
        }

        item(key = "data") {
            Column {
                Kicker("YOUR DATA")
                Spacer(Modifier.height(10.dp))
                WarmCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 2.dp)) {
                    DataRow(
                        icon = StillIcons.FileDownload,
                        iconTint = Forest,
                        iconBackground = Lime.copy(alpha = 0.35f),
                        title = "Back up data",
                        description = "Save sessions, tasks, settings, blockers and water log.",
                        onClick = { exportLauncher.launch("still-backup-${LocalDate.now()}.json") }
                    )
                    SettingsDivider()
                    DataRow(
                        icon = StillIcons.FileUpload,
                        iconTint = Forest,
                        iconBackground = Lime.copy(alpha = 0.35f),
                        title = "Import backup",
                        description = "Restore everything from a backup file.",
                        onClick = {
                            importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                        }
                    )
                }
                Spacer(Modifier.height(12.dp))
                WarmCard(
                    onClick = { showResetDialog = true },
                    contentPadding = PaddingValues(18.dp)
                ) {
                    DataRow(
                        icon = StillIcons.DeleteOutline,
                        iconTint = Coral,
                        iconBackground = CoralSoft,
                        title = "Reset all data",
                        description = "Clear sessions, tasks and preferences.",
                        onClick = null
                    )
                }
            }
        }

        item(key = "footer") {
            Text(
                text = "Still · Version 1.2",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                style = TextStyle(
                    fontFamily = Manrope,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                ),
                color = InkMuted.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
        }
    }

    val importUri = pendingImportUri
    if (importUri != null) {
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            containerColor = SurfaceWarm,
            shape = RoundedCornerShape(30.dp),
            title = {
                Text(
                    text = "Import this backup?",
                    style = TextStyle(
                        fontFamily = Fraunces,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 24.sp,
                        lineHeight = 29.sp
                    ),
                    color = Ink
                )
            },
            text = {
                Text(
                    text = "This replaces your sessions, tasks, settings, blocker rules and water log with the backup file. The timer stops. It cannot be undone.",
                    style = TextStyle(
                        fontFamily = Manrope,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        lineHeight = 21.sp
                    ),
                    color = InkMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportBackup(importUri)
                        pendingImportUri = null
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Forest,
                        contentColor = WhiteWarm
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Import backup",
                        style = TextStyle(
                            fontFamily = Manrope,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportUri = null }) {
                    Text(
                        text = "Cancel",
                        style = TextStyle(
                            fontFamily = Manrope,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        ),
                        color = Forest
                    )
                }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = SurfaceWarm,
            shape = RoundedCornerShape(30.dp),
            title = {
                Text(
                    text = "Start fresh?",
                    style = TextStyle(
                        fontFamily = Fraunces,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 24.sp,
                        lineHeight = 29.sp
                    ),
                    color = Ink
                )
            },
            text = {
                Text(
                    text = "This clears every session, task, setting, blocker rule and water log on this device. It cannot be undone.",
                    style = TextStyle(
                        fontFamily = Manrope,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        lineHeight = 21.sp
                    ),
                    color = InkMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAll()
                        showResetDialog = false
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Coral,
                        contentColor = WhiteWarm
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Reset everything",
                        style = TextStyle(
                            fontFamily = Manrope,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(
                        text = "Keep my data",
                        style = TextStyle(
                            fontFamily = Manrope,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        ),
                        color = Forest
                    )
                }
            }
        )
    }
}

@Composable
private fun DataRow(
    icon: ImageVector,
    iconTint: Color,
    iconBackground: Color,
    title: String,
    description: String,
    onClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(iconBackground),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = Manrope,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    lineHeight = 20.sp
                ),
                color = Ink
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = TextStyle(
                    fontFamily = Manrope,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                ),
                color = InkMuted
            )
        }
        if (onClick != null) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(ParchmentDeep),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = StillIcons.ChevronRight,
                    contentDescription = null,
                    tint = Ink,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
internal fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 2.dp),
        thickness = 1.dp,
        color = Line.copy(alpha = 0.85f)
    )
}

@Composable
internal fun StepperRow(
    title: String,
    description: String,
    value: Int,
    valueText: String,
    range: IntRange,
    step: Int,
    enabled: Boolean,
    valueWidth: Dp = 50.dp,
    onChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = Manrope,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    lineHeight = 20.sp
                ),
                color = Ink
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = description,
                style = TextStyle(
                    fontFamily = Manrope,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                ),
                color = InkMuted
            )
        }
        Spacer(Modifier.width(8.dp))
        StepButton(
            icon = StillIcons.Remove,
            description = "Decrease $title",
            enabled = enabled && value > range.first,
            onClick = { onChange((value - step).coerceAtLeast(range.first)) }
        )
        Text(
            text = valueText,
            modifier = Modifier.width(valueWidth),
            style = TextStyle(
                fontFamily = Manrope,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                lineHeight = 18.sp
            ),
            color = if (enabled) Ink else InkMuted.copy(alpha = 0.55f),
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        StepButton(
            icon = StillIcons.Add,
            description = "Increase $title",
            enabled = enabled && value < range.last,
            onClick = { onChange((value + step).coerceAtMost(range.last)) }
        )
    }
}

@Composable
private fun StepButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(if (enabled) Parchment else Parchment.copy(alpha = 0.45f))
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) Forest else InkMuted.copy(alpha = 0.35f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
internal fun ToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = Manrope,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    lineHeight = 20.sp
                ),
                color = Ink
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = description,
                style = TextStyle(
                    fontFamily = Manrope,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                ),
                color = InkMuted
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.semantics { contentDescription = title },
            colors = SwitchDefaults.colors(
                checkedThumbColor = ForestDeep,
                checkedTrackColor = Lime,
                checkedBorderColor = Lime,
                uncheckedThumbColor = SurfaceWarm,
                uncheckedTrackColor = ParchmentDeep,
                uncheckedBorderColor = Line
            )
        )
    }
}
