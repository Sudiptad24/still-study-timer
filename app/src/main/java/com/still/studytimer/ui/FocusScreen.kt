package com.still.studytimer.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.still.studytimer.data.AppState
import com.still.studytimer.data.FocusTags
import com.still.studytimer.data.TaskItem
import com.still.studytimer.data.TimerMode
import com.still.studytimer.data.TimerState
import com.still.studytimer.data.TimerStatus
import com.still.studytimer.domain.StudyLogic
import com.still.studytimer.ui.theme.Coral
import com.still.studytimer.ui.theme.CoralSoft
import com.still.studytimer.ui.theme.Forest
import com.still.studytimer.ui.theme.ForestBrush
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
import com.still.studytimer.ui.theme.Sage
import com.still.studytimer.ui.theme.SurfaceWarm
import com.still.studytimer.ui.theme.WhiteWarm
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FocusScreen(
    state: AppState,
    onToggleStartPause: () -> Unit,
    onReset: () -> Unit,
    onSelectMode: (TimerMode) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onAddTask: (String) -> Unit,
    onToggleTask: (Long) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onSelectTask: (Long?) -> Unit,
    onSelectTag: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val now = LocalDateTime.now()
    val today = now.toLocalDate()
    val zone = remember { ZoneId.systemDefault() }
    val dateLine = remember(today) {
        today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()))
    }
    val greeting = StudyLogic.greetingForHour(now.hour)
    val activeTask = state.tasks.firstOrNull { it.id == state.activeTaskId && !it.done }
    val sessionsToday = remember(state.sessions, today) {
        StudyLogic.sessionsOn(state.sessions, today, zone)
    }
    val minutesToday = remember(state.sessions, today) {
        StudyLogic.minutesOn(state.sessions, today, zone)
    }
    val streak = remember(state.sessions, today) {
        StudyLogic.currentStreak(state.sessions, today, zone)
    }
    val nextAfterFocus = remember(sessionsToday) {
        StudyLogic.nextModeAfter(TimerMode.FOCUS, sessionsToday)
    }
    val strictLocked = StudyLogic.isStrictLocked(state.timer, state.settings)
    var showTaskPicker by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "header") {
            FocusHeader(greeting = greeting, dateLine = dateLine, streak = streak)
        }
        item(key = "timer") {
            TimerHero(
                timer = state.timer,
                focusMinutes = state.settings.focusMinutes,
                activeTaskTitle = activeTask?.title,
                nextBreakMode = nextAfterFocus,
                strictLocked = strictLocked,
                onToggleStartPause = onToggleStartPause,
                onReset = onReset,
                onSelectMode = onSelectMode,
                onSelectPreset = onSelectPreset,
                onOpenTasks = { showTaskPicker = true }
            )
        }
        item(key = "tag") {
            FocusTagCard(
                selectedTag = state.focusTag,
                enabled = state.timer.status != TimerStatus.RUNNING,
                onSelectTag = onSelectTag
            )
        }
        item(key = "goal") {
            TodayGoalCard(
                minutesToday = minutesToday,
                sessionsToday = sessionsToday,
                goal = state.settings.dailyGoalSessions
            )
        }
        item(key = "task") {
            CurrentTaskCard(
                activeTask = activeTask,
                openTasks = state.tasks.count { !it.done },
                onClick = { showTaskPicker = true }
            )
        }
    }

    if (showTaskPicker) {
        TaskPickerDialog(
            tasks = state.tasks,
            activeTaskId = activeTask?.id,
            onDismiss = { showTaskPicker = false },
            onAdd = onAddTask,
            onSelect = { id ->
                onSelectTask(id)
                showTaskPicker = false
            },
            onToggle = onToggleTask,
            onDelete = onDeleteTask
        )
    }
}

@Composable
private fun FocusHeader(greeting: String, dateLine: String, streak: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = greeting,
                style = TextStyle(
                    fontFamily = Fraunces,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 32.sp,
                    lineHeight = 36.sp,
                    letterSpacing = (-0.4).sp
                ),
                color = Ink
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = dateLine,
                style = TextStyle(
                    fontFamily = Manrope,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                ),
                color = InkMuted
            )
        }
        Spacer(Modifier.width(8.dp))
        StreakPill(days = streak)
    }
}

@Composable
private fun StreakPill(days: Int) {
    Surface(
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = "$days day streak"
        },
        shape = RoundedCornerShape(22.dp),
        color = SurfaceWarm,
        border = BorderStroke(1.dp, Line)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = StillIcons.LocalFireDepartment,
                contentDescription = null,
                tint = Coral,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(5.dp))
            Column {
                Text(
                    text = days.toString(),
                    style = TextStyle(
                        fontFamily = Manrope,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        lineHeight = 16.sp
                    ),
                    color = Ink
                )
                Text(
                    text = if (days == 1) "DAY" else "DAYS",
                    style = TextStyle(
                        fontFamily = Manrope,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.5.sp,
                        lineHeight = 10.sp,
                        letterSpacing = 0.9.sp
                    ),
                    color = InkMuted
                )
            }
        }
    }
}

@Composable
private fun TimerHero(
    timer: TimerState,
    focusMinutes: Int,
    activeTaskTitle: String?,
    nextBreakMode: TimerMode,
    strictLocked: Boolean,
    onToggleStartPause: () -> Unit,
    onReset: () -> Unit,
    onSelectMode: (TimerMode) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onOpenTasks: () -> Unit
) {
    val isRunning = timer.status == TimerStatus.RUNNING
    val isCompleted = timer.status == TimerStatus.COMPLETED
    val isFocus = timer.mode == TimerMode.FOCUS
    val accent = if (isFocus) Lime else Peach
    val shape = RoundedCornerShape(34.dp)
    val targetProgress = when {
        isCompleted -> 1f
        else -> (timer.remainingMillis.toFloat() / timer.totalMillis.coerceAtLeast(1L).toFloat())
            .coerceIn(0f, 1f)
    }
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(
            durationMillis = if (isRunning) 260 else 450,
            easing = LinearEasing
        ),
        label = "timerProgress"
    )

    val kicker = when {
        isCompleted && isFocus -> "FOCUS COMPLETE"
        isCompleted -> "BREAK COMPLETE"
        timer.status == TimerStatus.PAUSED -> "PAUSED"
        strictLocked -> "STRICT FOCUS"
        timer.mode == TimerMode.FOCUS -> "DEEP FOCUS"
        timer.mode == TimerMode.SHORT_BREAK -> "SHORT BREAK"
        else -> "LONG BREAK"
    }
    val buttonLabel = when {
        strictLocked -> "Stay focused"
        timer.status == TimerStatus.RUNNING -> "Pause"
        timer.status == TimerStatus.PAUSED -> "Resume"
        timer.status == TimerStatus.COMPLETED -> if (isFocus) "Start break" else "Start focus"
        else -> if (isFocus) "Start focus" else "Start break"
    }
    val buttonIcon = when {
        strictLocked -> StillIcons.Lock
        isRunning -> StillIcons.Pause
        else -> StillIcons.PlayArrow
    }
    val buttonColor = if (isRunning) WhiteWarm else Lime

    val buttonText = ForestDeep

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = shape,
                ambientColor = Forest.copy(alpha = 0.24f),
                spotColor = Forest.copy(alpha = 0.34f)
            )
            .clip(shape)
            .background(ForestBrush)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val hairline = 1.dp.toPx()
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = size.width * 0.52f,
                center = Offset(size.width * 0.98f, -size.height * 0.08f),
                style = Stroke(width = hairline)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.04f),
                radius = size.width * 0.38f,
                center = Offset(size.width * 0.98f, -size.height * 0.08f),
                style = Stroke(width = hairline)
            )
            drawCircle(
                color = Lime.copy(alpha = 0.055f),
                radius = size.width * 0.22f,
                center = Offset(-size.width * 0.03f, size.height * 0.92f)
            )
        }

        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White.copy(alpha = 0.07f))
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TimerMode.entries.forEach { mode ->
                    val selected = mode == timer.mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) Lime else Color.Transparent)
                            .selectable(
                                selected = selected,
                                enabled = !isRunning,
                                role = Role.Tab,
                                onClick = { onSelectMode(mode) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.displayName,
                            style = TextStyle(
                                fontFamily = Manrope,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp
                            ),
                            color = if (selected) {
                                ForestDeep
                            } else {
                                WhiteWarm.copy(alpha = if (isRunning) 0.38f else 0.72f)
                            },
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Box(
                modifier = Modifier.size(236.dp),
                contentAlignment = Alignment.Center
            ) {
                TimerRing(
                    progress = progress,
                    accent = accent,
                    modifier = Modifier.fillMaxSize()
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = kicker,
                        style = TextStyle(
                            fontFamily = Manrope,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp,
                            letterSpacing = 1.5.sp
                        ),
                        color = accent.copy(alpha = 0.94f),
                        maxLines = 1
                    )
                    Spacer(Modifier.height(6.dp))
                    if (isCompleted) {
                        Text(
                            text = "Done.",
                            style = TextStyle(
                                fontFamily = Fraunces,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 50.sp,
                                lineHeight = 54.sp,
                                letterSpacing = (-0.8).sp
                            ),
                            color = WhiteWarm,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (isFocus) {
                                val breakName = if (nextBreakMode == TimerMode.LONG_BREAK) "Long" else "Short"
                                "$breakName break next"
                            } else {
                                "Focus session next"
                            },
                            style = TextStyle(
                                fontFamily = Manrope,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            ),
                            color = WhiteWarm.copy(alpha = 0.66f),
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    } else {
                        Text(
                            text = StudyLogic.formatClock(timer.remainingMillis),
                            style = TextStyle(
                                fontFamily = Fraunces,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 58.sp,
                                lineHeight = 62.sp,
                                letterSpacing = (-1.5).sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = WhiteWarm,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .widthIn(max = 172.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.09f))
                                .clickable(role = Role.Button, onClick = onOpenTasks)
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = StillIcons.MenuBook,
                                contentDescription = null,
                                tint = accent.copy(alpha = 0.92f),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = activeTaskTitle ?: "Set an intention",
                                style = TextStyle(
                                    fontFamily = Manrope,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp,
                                    lineHeight = 15.sp
                                ),
                                color = WhiteWarm.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            if (isFocus) {
                val presets = remember(focusMinutes) {
                    (listOf(25, 50, 90) + focusMinutes).distinct().sorted()
                }
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        presets.forEach { minutes ->
                            val selected = focusMinutes == minutes
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (selected) WhiteWarm.copy(alpha = 0.14f) else Color.Transparent
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) {
                                            WhiteWarm.copy(alpha = 0.32f)
                                        } else {
                                            WhiteWarm.copy(alpha = 0.10f)
                                        },
                                        shape = RoundedCornerShape(50)
                                    )
                                    .selectable(
                                        selected = selected,
                                        enabled = !isRunning,
                                        role = Role.RadioButton,
                                        onClick = { onSelectPreset(minutes) }
                                    )
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = "$minutes min",
                                    style = TextStyle(
                                        fontFamily = Manrope,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.5.sp,
                                        lineHeight = 15.sp
                                    ),
                                    color = if (selected) {
                                        WhiteWarm
                                    } else {
                                        WhiteWarm.copy(alpha = if (isRunning) 0.35f else 0.6f)
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "Step away. Let your mind settle.",
                    modifier = Modifier.padding(vertical = 6.dp),
                    style = TextStyle(
                        fontFamily = Manrope,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    ),
                    color = WhiteWarm.copy(alpha = 0.6f)
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (timer.status != TimerStatus.IDLE && !strictLocked) {
                    Surface(
                        onClick = onReset,
                        modifier = Modifier.size(56.dp),
                        shape = CircleShape,
                        color = Color.Transparent,
                        contentColor = WhiteWarm,
                        border = BorderStroke(1.dp, WhiteWarm.copy(alpha = 0.22f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = StillIcons.RestartAlt,
                                contentDescription = "Reset timer",
                                tint = WhiteWarm,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                }
                Surface(
                    onClick = onToggleStartPause,
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp),
                    shape = RoundedCornerShape(30.dp),
                    color = buttonColor,
                    contentColor = buttonText
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = buttonIcon,
                            contentDescription = null,
                            tint = buttonText,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = buttonLabel,
                            style = TextStyle(
                                fontFamily = Manrope,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                lineHeight = 20.sp
                            ),
                            color = buttonText,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerRing(progress: Float, accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 10.dp.toPx()
        val inset = stroke / 2f + 3.dp.toPx()
        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = Color.White.copy(alpha = 0.10f),
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        val clamped = progress.coerceIn(0f, 1f)
        if (clamped > 0.002f) {
            val sweep = 360f * clamped
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            val radius = arcSize.width / 2f
            val angle = Math.toRadians((-90f + sweep).toDouble())
            val center = Offset(
                x = size.width / 2f + radius * cos(angle).toFloat(),
                y = size.height / 2f + radius * sin(angle).toFloat()
            )
            drawCircle(
                color = ForestDeep.copy(alpha = 0.92f),
                radius = 7.5.dp.toPx(),
                center = center
            )
            drawCircle(
                color = accent,
                radius = 4.dp.toPx(),
                center = center
            )
        }
    }
}

@Composable
private fun FocusTagCard(
    selectedTag: String,
    enabled: Boolean,
    onSelectTag: (String) -> Unit
) {
    WarmCard(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)) {
        Kicker("FOCUS TAG")
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Tag this session",
            style = TextStyle(
                fontFamily = Fraunces,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                lineHeight = 25.sp,
                letterSpacing = (-0.2).sp
            ),
            color = Ink
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FocusTags.PRESETS.forEach { tag ->
                val selected = tag == selectedTag
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) Forest else Parchment)
                        .border(
                            width = 1.dp,
                            color = if (selected) Forest else Line,
                            shape = RoundedCornerShape(50)
                        )
                        .selectable(
                            selected = selected,
                            enabled = enabled,
                            role = Role.RadioButton,
                            onClick = { onSelectTag(tag) }
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = tag,
                        style = TextStyle(
                            fontFamily = Manrope,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp
                        ),
                        color = if (selected) {
                            WhiteWarm
                        } else if (enabled) {
                            Ink
                        } else {
                            InkMuted.copy(alpha = 0.5f)
                        },
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (enabled) {
                "Each finished focus session is saved with this tag."
            } else {
                "The tag is locked while the timer runs."
            },
            style = TextStyle(
                fontFamily = Manrope,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 16.sp
            ),
            color = InkMuted
        )
    }
}

@Composable
private fun TodayGoalCard(minutesToday: Int, sessionsToday: Int, goal: Int) {
    val done = sessionsToday.coerceAtMost(goal)
    val goalMet = done >= goal
    val remaining = (goal - done).coerceAtLeast(0)

    WarmCard(contentPadding = PaddingValues(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Kicker("TODAY'S GOAL")
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${StudyLogic.formatMinutesTotal(minutesToday)} focused",
                    style = TextStyle(
                        fontFamily = Fraunces,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 26.sp,
                        lineHeight = 31.sp,
                        letterSpacing = (-0.3).sp
                    ),
                    color = Ink
                )
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                modifier = Modifier.semantics {
                    contentDescription = "$done of $goal sessions done"
                },
                shape = RoundedCornerShape(50),
                color = if (goalMet) Lime else Parchment
            ) {
                Text(
                    text = "$done / $goal",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    style = TextStyle(
                        fontFamily = Manrope,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp
                    ),
                    color = ForestDeep
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(goal) { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(if (index < done) Forest else ParchmentDeep)
                )
            }
        }
        Spacer(Modifier.height(11.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$sessionsToday ${if (sessionsToday == 1) "session" else "sessions"} today",
                style = TextStyle(
                    fontFamily = Manrope,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp
                ),
                color = InkMuted
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (goalMet) {
                    Icon(
                        imageVector = StillIcons.Check,
                        contentDescription = null,
                        tint = Forest,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = if (goalMet) {
                        "Goal complete"
                    } else {
                        "$remaining ${if (remaining == 1) "session" else "sessions"} to go"
                    },
                    style = TextStyle(
                        fontFamily = Manrope,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp
                    ),
                    color = if (goalMet) Forest else InkMuted
                )
            }
        }
    }
}

@Composable
private fun CurrentTaskCard(activeTask: TaskItem?, openTasks: Int, onClick: () -> Unit) {
    WarmCard(onClick = onClick, contentPadding = PaddingValues(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Sage),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = StillIcons.MenuBook,
                    contentDescription = null,
                    tint = Forest,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Kicker("NOW STUDYING", fontSize = 10)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = activeTask?.title ?: "Set your intention",
                    style = TextStyle(
                        fontFamily = Manrope,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        lineHeight = 21.sp
                    ),
                    color = Ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = when {
                        activeTask != null && openTasks > 1 -> "Tap to switch tasks · $openTasks open"
                        activeTask != null -> "Tap to switch or edit tasks"
                        else -> "Pick one small thing to finish"
                    },
                    style = TextStyle(
                        fontFamily = Manrope,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    ),
                    color = InkMuted
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(ParchmentDeep),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = StillIcons.ChevronRight,
                    contentDescription = null,
                    tint = Ink,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun TaskPickerDialog(
    tasks: List<TaskItem>,
    activeTaskId: Long?,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
    onSelect: (Long) -> Unit,
    onToggle: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    var draft by rememberSaveable { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val sortedTasks = remember(tasks) {
        tasks.sortedWith(compareBy<TaskItem> { it.done }.thenByDescending { it.createdAt })
    }
    val submit = {
        val clean = draft.trim()
        if (clean.isNotEmpty()) {
            onAdd(clean)
            draft = ""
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
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 24.dp),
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
                Column(
                    modifier = Modifier
                        .padding(22.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Kicker("ON YOUR DESK")
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "What are you studying?",
                                style = TextStyle(
                                    fontFamily = Fraunces,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 25.sp,
                                    lineHeight = 29.sp,
                                    letterSpacing = (-0.3).sp
                                ),
                                color = Ink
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
                                contentDescription = "Close task picker",
                                tint = Ink,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Choose one clear task for this session.",
                        style = TextStyle(
                            fontFamily = Manrope,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        ),
                        color = InkMuted
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.replace("\n", "").take(80) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                text = "e.g. Calculus problem set",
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
                        trailingIcon = {
                            IconButton(
                                onClick = submit,
                                enabled = draft.isNotBlank()
                            ) {
                                Icon(
                                    imageVector = StillIcons.Add,
                                    contentDescription = "Add task",
                                    tint = if (draft.isNotBlank()) Forest else InkMuted.copy(alpha = 0.35f)
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Done,
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                submit()
                                focusManager.clearFocus()
                            }
                        )
                    )

                    if (sortedTasks.isEmpty()) {
                        Spacer(Modifier.height(18.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Parchment.copy(alpha = 0.6f))
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = StillIcons.AutoAwesome,
                                contentDescription = null,
                                tint = Forest,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Add one clear task above. It will show up on your timer.",
                                style = TextStyle(
                                    fontFamily = Manrope,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp
                                ),
                                color = InkMuted
                            )
                        }
                    } else {
                        Spacer(Modifier.height(16.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            sortedTasks.forEach { task ->
                                TaskRow(
                                    task = task,
                                    selected = task.id == activeTaskId && !task.done,
                                    onSelect = { onSelect(task.id) },
                                    onToggle = { onToggle(task.id) },
                                    onDelete = { onDelete(task.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskRow(
    task: TaskItem,
    selected: Boolean,
    onSelect: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Sage.copy(alpha = 0.8f) else Parchment.copy(alpha = 0.65f))
            .clickable(
                enabled = !task.done,
                role = Role.Button,
                onClick = onSelect
            )
            .padding(start = 12.dp, end = 4.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(25.dp)
                .clip(CircleShape)
                .background(if (task.done) Forest else Color.Transparent)
                .border(
                    width = 1.5.dp,
                    color = if (task.done) Forest else InkMuted.copy(alpha = 0.5f),
                    shape = CircleShape
                )
                .toggleable(
                    value = task.done,
                    role = Role.Checkbox,
                    onValueChange = { onToggle() }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (task.done) {
                Icon(
                    imageVector = StillIcons.Check,
                    contentDescription = "Mark task as not done",
                    tint = Lime,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                style = TextStyle(
                    fontFamily = Manrope,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    lineHeight = 19.sp,
                    textDecoration = if (task.done) TextDecoration.LineThrough else null
                ),
                color = if (task.done) InkMuted else Ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (selected) {
                Spacer(Modifier.height(2.dp))
                Kicker("CURRENT FOCUS", color = Forest, fontSize = 9)
            }
        }
        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = StillIcons.DeleteOutline,
                contentDescription = "Delete task",
                tint = InkMuted.copy(alpha = 0.62f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
