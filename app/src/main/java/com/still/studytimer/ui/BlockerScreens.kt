package com.still.studytimer.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.still.studytimer.block.ProtectionFlags
import com.still.studytimer.block.ProtectionStatus
import com.still.studytimer.data.AppState
import com.still.studytimer.data.ReelUsageStore
import com.still.studytimer.data.ReelsLimitMode
import com.still.studytimer.domain.BlockLogic
import com.still.studytimer.ui.theme.Coral
import com.still.studytimer.ui.theme.CoralSoft
import com.still.studytimer.ui.theme.Forest
import com.still.studytimer.ui.theme.Fraunces
import com.still.studytimer.ui.theme.Ink
import com.still.studytimer.ui.theme.InkMuted
import com.still.studytimer.ui.theme.Lime
import com.still.studytimer.ui.theme.Line
import com.still.studytimer.ui.theme.Manrope
import com.still.studytimer.ui.theme.Parchment
import com.still.studytimer.ui.theme.ParchmentDeep
import com.still.studytimer.ui.theme.Sage
import com.still.studytimer.ui.theme.SurfaceWarm
import com.still.studytimer.ui.theme.WhiteWarm
import java.util.Locale

private data class LaunchableApp(
    val packageName: String,
    val label: String
)

@Composable
internal fun rememberProtectionFlags(): ProtectionFlags {
    val context = LocalContext.current
    var flags by remember { mutableStateOf(ProtectionStatus.read(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                flags = ProtectionStatus.read(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return flags
}

@Composable
fun AppBlockerScreen(
    state: AppState,
    onBack: () -> Unit,
    onBlockerEnabled: (Boolean) -> Unit,
    onFocusShield: (Boolean) -> Unit,
    onDailyLimitEnabled: (Boolean) -> Unit,
    onDailyLimitMinutes: (Int) -> Unit,
    onSetAllowedApps: (List<String>) -> Unit,
    onSetLimitedApps: (List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val flags = rememberProtectionFlags()
    val blocker = state.blocker
    var allowedPickerSlot by remember { mutableStateOf<Int?>(null) }
    var showLimitedPicker by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "header") {
            BlockerHeader(
                kicker = "PROTECTION",
                title = "App blocker.",
                subtitle = "Lock other apps while you focus, and set daily use limits.",
                onBack = onBack
            )
        }

        item(key = "permissions") {
            Column {
                Kicker("SETUP")
                Spacer(Modifier.height(10.dp))
                WarmCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)) {
                    PermissionRow(
                        icon = StillIcons.Shield,
                        title = "Accessibility service",
                        description = "Lets Still see which app is open.",
                        granted = flags.accessibility,
                        onClick = { ProtectionStatus.openAccessibilitySettings(context) }
                    )
                    SettingsDivider()
                    PermissionRow(
                        icon = StillIcons.Block,
                        title = "Display over other apps",
                        description = "Shows the block screen over blocked apps.",
                        granted = flags.overlay,
                        onClick = { ProtectionStatus.openOverlaySettings(context) }
                    )
                    SettingsDivider()
                    PermissionRow(
                        icon = StillIcons.Notifications,
                        title = "Do Not Disturb access",
                        description = "Turns on DND while focus runs.",
                        granted = flags.dnd,
                        onClick = { ProtectionStatus.openDndSettings(context) }
                    )
                    SettingsDivider()
                    PermissionRow(
                        icon = StillIcons.Timer,
                        title = "Usage access",
                        description = "Counts daily app time for limits.",
                        granted = flags.usageAccess,
                        onClick = { ProtectionStatus.openUsageAccessSettings(context) }
                    )
                }
            }
        }

        item(key = "blocker") {
            Column {
                Kicker("APP BLOCKER")
                Spacer(Modifier.height(10.dp))
                WarmCard(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 2.dp)) {
                    ToggleRow(
                        title = "App blocker",
                        description = "Turn the focus shield and daily limits on.",
                        checked = blocker.enabled,
                        onCheckedChange = onBlockerEnabled
                    )
                    SettingsDivider()
                    ToggleRow(
                        title = "Focus shield",
                        description = "During focus, block other apps and turn on Do Not Disturb.",
                        checked = blocker.focusShield,
                        enabled = blocker.enabled,
                        onCheckedChange = onFocusShield
                    )
                    SettingsDivider()
                    ToggleRow(
                        title = "Daily use limits",
                        description = "Block chosen apps after their daily limit.",
                        checked = blocker.dailyLimitEnabled,
                        enabled = blocker.enabled,
                        onCheckedChange = onDailyLimitEnabled
                    )
                    SettingsDivider()
                    StepperRow(
                        title = "Daily limit per app",
                        description = "Time allowed each day",
                        value = blocker.dailyLimitMinutes,
                        valueText = "${blocker.dailyLimitMinutes} min",
                        range = 15..240,
                        step = 15,
                        enabled = blocker.enabled && blocker.dailyLimitEnabled,
                        valueWidth = 64.dp,
                        onChange = onDailyLimitMinutes
                    )
                }
                if (blocker.enabled && blocker.dailyLimitEnabled && !flags.usageAccess) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Allow usage access above so Still can count app time.",
                        modifier = Modifier.padding(horizontal = 6.dp),
                        style = TextStyle(
                            fontFamily = Manrope,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        ),
                        color = Coral
                    )
                }
            }
        }

        item(key = "allowed") {
            Column {
                Kicker("ALLOWED DURING FOCUS")
                Spacer(Modifier.height(10.dp))
                WarmCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)) {
                    Text(
                        text = "Up to 3 apps",
                        style = TextStyle(
                            fontFamily = Fraunces,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 21.sp,
                            lineHeight = 26.sp,
                            letterSpacing = (-0.2).sp
                        ),
                        color = Ink
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Phone, WhatsApp, alarms and system screens stay open always.",
                        style = TextStyle(
                            fontFamily = Manrope,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        ),
                        color = InkMuted
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(BlockLogic.MAX_ALLOWED_APPS) { index ->
                            val packageName = blocker.allowedApps.getOrNull(index)
                            AllowedAppSlot(
                                index = index,
                                packageName = packageName,
                                onPick = { allowedPickerSlot = index },
                                onRemove = {
                                    if (packageName != null) {
                                        onSetAllowedApps(blocker.allowedApps - packageName)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        item(key = "limited") {
            Column {
                Kicker("LIMITED APPS")
                Spacer(Modifier.height(10.dp))
                WarmCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)) {
                    if (blocker.limitedApps.isEmpty()) {
                        Text(
                            text = "No apps yet. Add apps to limit how long you use them each day.",
                            modifier = Modifier.padding(vertical = 4.dp),
                            style = TextStyle(
                                fontFamily = Manrope,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp
                            ),
                            color = InkMuted
                        )
                    } else {
                        blocker.limitedApps.forEach { packageName ->
                            LimitedAppRow(
                                packageName = packageName,
                                onRemove = {
                                    onSetLimitedApps(blocker.limitedApps - packageName)
                                }
                            )
                        }
                    }
                    SettingsDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { showLimitedPicker = true }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Parchment),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = StillIcons.Add,
                                contentDescription = null,
                                tint = Forest,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = if (blocker.limitedApps.isEmpty()) "Choose apps" else "Change apps",
                            modifier = Modifier.weight(1f),
                            style = TextStyle(
                                fontFamily = Manrope,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp,
                                lineHeight = 19.sp
                            ),
                            color = Ink
                        )
                        Icon(
                            imageVector = StillIcons.ChevronRight,
                            contentDescription = null,
                            tint = InkMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    val slot = allowedPickerSlot
    if (slot != null) {
        AppPickerDialog(
            title = if (slot < blocker.allowedApps.size) "Replace allowed app" else "Choose an allowed app",
            subtitle = "This app stays open during focus.",
            multiSelect = false,
            selected = blocker.allowedApps.toSet(),
            onToggle = { packageName ->
                val updated = blocker.allowedApps.toMutableList()
                if (slot < updated.size) updated[slot] = packageName else updated.add(packageName)
                onSetAllowedApps(updated)
                allowedPickerSlot = null
            },
            onDismiss = { allowedPickerSlot = null }
        )
    }

    if (showLimitedPicker) {
        AppPickerDialog(
            title = "Choose limited apps",
            subtitle = "Each chosen app gets the same daily limit.",
            multiSelect = true,
            selected = blocker.limitedApps.toSet(),
            onToggle = { packageName ->
                val updated = blocker.limitedApps.toMutableList()
                if (packageName in updated) updated.remove(packageName) else updated.add(packageName)
                onSetLimitedApps(updated)
            },
            onDismiss = { showLimitedPicker = false }
        )
    }
}

@Composable
fun ReelsBlockerScreen(
    state: AppState,
    onBack: () -> Unit,
    onReelsEnabled: (Boolean) -> Unit,
    onReelsMode: (ReelsLimitMode) -> Unit,
    onReelsDailyCount: (Int) -> Unit,
    onReelsDailyMinutes: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val flags = rememberProtectionFlags()
    val reels = state.reels
    val usage = remember { ReelUsageStore(context).load() }
    var showUsage by remember { mutableStateOf(usage) }

    LaunchedRefresh(onResume = { showUsage = ReelUsageStore(context).load() })

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "header") {
            BlockerHeader(
                kicker = "PROTECTION",
                title = "Reels blocker.",
                subtitle = "Cap the short videos that eat your study time.",
                onBack = onBack
            )
        }

        item(key = "permissions") {
            Column {
                Kicker("SETUP")
                Spacer(Modifier.height(10.dp))
                WarmCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)) {
                    PermissionRow(
                        icon = StillIcons.Shield,
                        title = "Accessibility service",
                        description = "Lets Still spot Reels and Shorts screens.",
                        granted = flags.accessibility,
                        onClick = { ProtectionStatus.openAccessibilitySettings(context) }
                    )
                    SettingsDivider()
                    PermissionRow(
                        icon = StillIcons.Block,
                        title = "Display over other apps",
                        description = "Shows the block screen over the app.",
                        granted = flags.overlay,
                        onClick = { ProtectionStatus.openOverlaySettings(context) }
                    )
                }
            }
        }

        item(key = "reels") {
            Column {
                Kicker("REELS & SHORTS")
                Spacer(Modifier.height(10.dp))
                WarmCard(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 2.dp)) {
                    ToggleRow(
                        title = "Reels & Shorts blocker",
                        description = "Limit YouTube Shorts, Instagram and Facebook Reels, and TikTok.",
                        checked = reels.enabled,
                        onCheckedChange = onReelsEnabled
                    )
                    SettingsDivider()
                    Column(modifier = Modifier.padding(vertical = 12.dp)) {
                        Text(
                            text = "Limit by",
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
                            text = "Pick how Still counts your daily reels.",
                            style = TextStyle(
                                fontFamily = Manrope,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            ),
                            color = InkMuted
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ReelsLimitMode.entries.forEach { mode ->
                                val selected = mode == reels.mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(50))
                                        .background(if (selected) Forest else Parchment)
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) Forest else Line,
                                            shape = RoundedCornerShape(50)
                                        )
                                        .selectable(
                                            selected = selected,
                                            enabled = reels.enabled,
                                            role = Role.RadioButton,
                                            onClick = { onReelsMode(mode) }
                                        )
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mode.displayName,
                                        style = TextStyle(
                                            fontFamily = Manrope,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.5.sp,
                                            lineHeight = 16.sp
                                        ),
                                        color = when {
                                            selected -> WhiteWarm
                                            reels.enabled -> Ink
                                            else -> InkMuted.copy(alpha = 0.5f)
                                        },
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    SettingsDivider()
                    if (reels.mode == ReelsLimitMode.COUNT) {
                        StepperRow(
                            title = "Reels a day",
                            description = "0 blocks all reels",
                            value = reels.dailyCount,
                            valueText = if (reels.dailyCount == 0) "None" else reels.dailyCount.toString(),
                            range = 0..100,
                            step = 1,
                            enabled = reels.enabled,
                            valueWidth = 56.dp,
                            onChange = onReelsDailyCount
                        )
                    } else {
                        StepperRow(
                            title = "Watch time a day",
                            description = "0 blocks all reels",
                            value = reels.dailyMinutes,
                            valueText = if (reels.dailyMinutes == 0) "None" else "${reels.dailyMinutes}m",
                            range = 0..180,
                            step = 5,
                            enabled = reels.enabled,
                            valueWidth = 56.dp,
                            onChange = onReelsDailyMinutes
                        )
                    }
                    Column(modifier = Modifier.padding(bottom = 14.dp)) {
                        if (reels.mode == ReelsLimitMode.COUNT) {
                            PresetChips(
                                options = listOf(0, 5, 10, 15, 20, 30),
                                selected = reels.dailyCount,
                                label = { if (it == 0) "Block all" else it.toString() },
                                enabled = reels.enabled,
                                onSelect = onReelsDailyCount
                            )
                        } else {
                            PresetChips(
                                options = listOf(0, 5, 10, 15, 30, 60),
                                selected = reels.dailyMinutes,
                                label = { if (it == 0) "Block all" else "${it}m" },
                                enabled = reels.enabled,
                                onSelect = onReelsDailyMinutes
                            )
                        }
                    }
                    SettingsDivider()
                    Column(modifier = Modifier.padding(vertical = 14.dp)) {
                        Kicker("TODAY SO FAR", fontSize = 10)
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = "${showUsage.count} ${if (showUsage.count == 1) "reel" else "reels"} · ${formatWatchTime(showUsage.seconds)}",
                            style = TextStyle(
                                fontFamily = Fraunces,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 24.sp,
                                lineHeight = 29.sp
                            ),
                            color = Ink
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "Counts reset at midnight.",
                            style = TextStyle(
                                fontFamily = Manrope,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                lineHeight = 17.sp
                            ),
                            color = InkMuted
                        )
                    }
                }
            }
        }

        item(key = "about") {
            WarmCard(color = Parchment.copy(alpha = 0.7f), contentPadding = PaddingValues(18.dp)) {
                Kicker("HOW IT WORKS")
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (reels.mode == ReelsLimitMode.COUNT) {
                        "Each reel you open or swipe to counts as one. When the daily limit is used up, a block screen covers Reels until tomorrow."
                    } else {
                        "Still counts the seconds while Reels or Shorts are on screen. When the daily limit is used up, a block screen covers Reels until tomorrow."
                    },
                    style = TextStyle(
                        fontFamily = Manrope,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    ),
                    color = InkMuted
                )
            }
        }
    }
}

@Composable
private fun LaunchedRefresh(onResume: () -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) onResume()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

private fun formatWatchTime(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val minutes = safe / 60
    val rest = safe % 60
    return if (minutes <= 0) "${rest}s" else "${minutes}m ${rest}s"
}

@Composable
private fun BlockerHeader(
    kicker: String,
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(SurfaceWarm)
                    .border(1.dp, Line, CircleShape)
                    .clickable(role = Role.Button, onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = StillIcons.ArrowBack,
                    contentDescription = "Go back",
                    tint = Ink,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Kicker(kicker)
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = TextStyle(
                fontFamily = Fraunces,
                fontWeight = FontWeight.SemiBold,
                fontSize = 32.sp,
                lineHeight = 36.sp,
                letterSpacing = (-0.4).sp
            ),
            color = Ink
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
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

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (granted) Lime.copy(alpha = 0.45f) else CoralSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (granted) Forest else Coral,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = Manrope,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    lineHeight = 19.sp
                ),
                color = Ink
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = description,
                style = TextStyle(
                    fontFamily = Manrope,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                ),
                color = InkMuted
            )
        }
        Spacer(Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(50),
            color = if (granted) Sage else ParchmentDeep
        ) {
            Text(
                text = if (granted) "On" else "Allow",
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                style = TextStyle(
                    fontFamily = Manrope,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                ),
                color = Ink
            )
        }
    }
}

@Composable
private fun AllowedAppSlot(
    index: Int,
    packageName: String?,
    onPick: () -> Unit,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val label = remember(packageName) { packageName?.let { loadAppLabel(context, it) } }
    val icon = remember(packageName) { packageName?.let { loadAppIcon(context, it) } }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Parchment.copy(alpha = 0.65f))
            .clickable(role = Role.Button, onClick = onPick)
            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = null,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ParchmentDeep),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = StillIcons.Add,
                    contentDescription = null,
                    tint = InkMuted,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Kicker("ALLOWED APP ${index + 1}", fontSize = 9)
            Spacer(Modifier.height(2.dp))
            Text(
                text = label ?: "Choose an app",
                style = TextStyle(
                    fontFamily = Manrope,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    lineHeight = 19.sp
                ),
                color = if (label != null) Ink else InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (packageName != null) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = StillIcons.Close,
                    contentDescription = "Remove allowed app",
                    tint = InkMuted,
                    modifier = Modifier.size(17.dp)
                )
            }
        } else {
            Icon(
                imageVector = StillIcons.ChevronRight,
                contentDescription = null,
                tint = InkMuted,
                modifier = Modifier
                    .size(20.dp)
                    .padding(end = 6.dp)
            )
        }
    }
}

@Composable
private fun LimitedAppRow(packageName: String, onRemove: () -> Unit) {
    val context = LocalContext.current
    val label = remember(packageName) { loadAppLabel(context, packageName) }
    val icon = remember(packageName) { loadAppIcon(context, packageName) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = null,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(ParchmentDeep)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontFamily = Manrope,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.5.sp,
                lineHeight = 19.sp
            ),
            color = Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        IconButton(
            onClick = onRemove,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = StillIcons.Close,
                contentDescription = "Remove $label",
                tint = InkMuted,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
private fun PresetChips(
    options: List<Int>,
    selected: Int,
    label: (Int) -> String,
    enabled: Boolean,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isSelected) Forest else Parchment)
                    .border(
                        width = 1.dp,
                        color = if (isSelected) Forest else Line,
                        shape = RoundedCornerShape(50)
                    )
                    .selectable(
                        selected = isSelected,
                        enabled = enabled,
                        role = Role.RadioButton,
                        onClick = { onSelect(option) }
                    )
                    .padding(horizontal = 13.dp, vertical = 7.dp)
            ) {
                Text(
                    text = label(option),
                    style = TextStyle(
                        fontFamily = Manrope,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    ),
                    color = when {
                        isSelected -> WhiteWarm
                        enabled -> Ink
                        else -> InkMuted.copy(alpha = 0.5f)
                    },
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AppPickerDialog(
    title: String,
    subtitle: String,
    multiSelect: Boolean,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val apps = remember { loadLaunchableApps(context) }
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val clean = query.trim().lowercase(Locale.getDefault())
        if (clean.isEmpty()) {
            apps
        } else {
            apps.filter { app ->
                app.label.lowercase(Locale.getDefault()).contains(clean) ||
                    app.packageName.lowercase(Locale.getDefault()).contains(clean)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(32.dp),
                color = SurfaceWarm,
                contentColor = Ink,
                border = BorderStroke(1.dp, Line),
                shadowElevation = 18.dp
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Kicker("PICK AN APP")
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = title,
                                style = TextStyle(
                                    fontFamily = Fraunces,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 24.sp,
                                    lineHeight = 29.sp,
                                    letterSpacing = (-0.2).sp
                                ),
                                color = Ink
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = subtitle,
                                style = TextStyle(
                                    fontFamily = Manrope,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp
                                ),
                                color = InkMuted
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Parchment)
                        ) {
                            Icon(
                                imageVector = StillIcons.Close,
                                contentDescription = "Close app picker",
                                tint = Ink,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it.replace("\n", "").take(40) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                text = "Search apps",
                                style = TextStyle(
                                    fontFamily = Manrope,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp
                                ),
                                color = InkMuted.copy(alpha = 0.62f)
                            )
                        },
                        textStyle = TextStyle(
                            fontFamily = Manrope,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Forest,
                            unfocusedBorderColor = Line,
                            cursorColor = Forest,
                            focusedContainerColor = Parchment.copy(alpha = 0.5f),
                            unfocusedContainerColor = Parchment.copy(alpha = 0.5f)
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
                    )
                    Spacer(Modifier.height(10.dp))
                    if (filtered.isEmpty()) {
                        Text(
                            text = "No apps found.",
                            modifier = Modifier.padding(vertical = 22.dp),
                            style = TextStyle(
                                fontFamily = Manrope,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp
                            ),
                            color = InkMuted
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 400.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(filtered, key = { it.packageName }) { app ->
                                AppPickerRow(
                                    app = app,
                                    selected = app.packageName in selected,
                                    multiSelect = multiSelect,
                                    onClick = { onToggle(app.packageName) }
                                )
                            }
                        }
                    }
                    if (multiSelect) {
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Forest,
                                contentColor = WhiteWarm
                            )
                        ) {
                            Text(
                                text = "Done",
                                style = TextStyle(
                                    fontFamily = Manrope,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppPickerRow(
    app: LaunchableApp,
    selected: Boolean,
    multiSelect: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val icon = remember(app.packageName) { loadAppIcon(context, app.packageName) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Sage.copy(alpha = 0.8f) else Color.Transparent)
            .selectable(
                selected = selected,
                role = if (multiSelect) Role.Checkbox else Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = null,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ParchmentDeep)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = app.label,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontFamily = Manrope,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.5.sp,
                lineHeight = 19.sp
            ),
            color = Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (multiSelect) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (selected) Forest else Color.Transparent)
                    .border(
                        width = 1.5.dp,
                        color = if (selected) Forest else InkMuted.copy(alpha = 0.4f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = StillIcons.Check,
                        contentDescription = null,
                        tint = Lime,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

private fun loadLaunchableApps(context: Context): List<LaunchableApp> {
    val pm = context.packageManager
    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val resolved = runCatching { pm.queryIntentActivities(launcherIntent, 0) }.getOrDefault(emptyList())
    val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val homePackages = runCatching {
        pm.queryIntentActivities(homeIntent, 0).mapNotNull { it.activityInfo?.packageName }.toSet()
    }.getOrDefault(emptySet())
    val own = context.packageName
    return resolved.asSequence()
        .mapNotNull { info ->
            val activityInfo = info.activityInfo ?: return@mapNotNull null
            val pkg = activityInfo.packageName
            if (pkg == own || pkg in BlockLogic.EMERGENCY_AND_SYSTEM_PACKAGES || pkg in homePackages) {
                return@mapNotNull null
            }
            val label = runCatching { info.loadLabel(pm).toString() }
                .getOrNull()
                ?.trim()
                .orEmpty()
                .ifEmpty { pkg }
            LaunchableApp(pkg, label)
        }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase(Locale.getDefault()) }
        .toList()
}

private fun loadAppLabel(context: Context, packageName: String): String = runCatching {
    val pm = context.packageManager
    pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
}.getOrDefault(packageName)

private fun loadAppIcon(context: Context, packageName: String): ImageBitmap? = runCatching {
    context.packageManager.getApplicationIcon(packageName)
        .toBitmap(96, 96)
        .asImageBitmap()
}.getOrNull()
