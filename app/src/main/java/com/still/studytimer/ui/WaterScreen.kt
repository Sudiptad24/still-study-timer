package com.still.studytimer.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.still.studytimer.block.ProtectionStatus
import com.still.studytimer.data.AppState
import com.still.studytimer.domain.WaterLogic
import com.still.studytimer.ui.theme.AquaDeep
import com.still.studytimer.ui.theme.AquaMid
import com.still.studytimer.ui.theme.AquaTop
import com.still.studytimer.ui.theme.Coral
import com.still.studytimer.ui.theme.CoralSoft
import com.still.studytimer.ui.theme.Forest
import com.still.studytimer.ui.theme.ForestBrush
import com.still.studytimer.ui.theme.ForestDeep
import com.still.studytimer.ui.theme.Fraunces
import com.still.studytimer.ui.theme.Ink
import com.still.studytimer.ui.theme.InkMuted
import com.still.studytimer.ui.theme.LidDeep
import com.still.studytimer.ui.theme.LidLight
import com.still.studytimer.ui.theme.Lime
import com.still.studytimer.ui.theme.Manrope
import com.still.studytimer.ui.theme.Parchment
import com.still.studytimer.ui.theme.ParchmentDeep
import com.still.studytimer.ui.theme.WhiteWarm
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

@Composable
fun WaterScreen(
    state: AppState,
    onAddGlass: () -> Unit,
    onRemoveGlass: () -> Unit,
    onRemindersEnabled: (Boolean) -> Unit,
    onGoal: (Int) -> Unit,
    onGlassMl: (Int) -> Unit,
    onStartHour: (Int) -> Unit,
    onEndHour: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val flags = rememberProtectionFlags()
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    val now = LocalDateTime.now()
    val today = now.toLocalDate()
    val zone = remember { ZoneId.systemDefault() }
    val todayKey = remember(today) { today.toString() }
    val dateLine = remember(today) {
        today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()))
    }
    val settings = state.waterSettings
    val glasses = WaterLogic.glassesFor(state.waterLog, todayKey)
    val goal = settings.goalGlasses.coerceIn(WaterLogic.GOAL_RANGE)
    val progress = WaterLogic.progress(glasses, goal)
    val totalMl = WaterLogic.totalMl(glasses, settings.glassMl)
    val goalMl = WaterLogic.totalMl(goal, settings.glassMl)
    val slots = remember(goal, settings.startHour, settings.endHour) {
        WaterLogic.reminderSlots(settings)
    }
    val next = WaterLogic.nextReminder(now, zone, settings, state.waterLog)
    val nextLabel = when {
        !settings.enabled -> "Reminders are off."
        glasses >= goal -> "Goal met for today."
        next == null -> "No reminder scheduled."
        else -> "Next reminder ${formatNext(next, now)}"
    }
    val toggleReminders: (Boolean) -> Unit = { checked ->
        if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !flags.notifications) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        onRemindersEnabled(checked)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "header") {
            Column {
                Text(
                    text = "Drink well.",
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
        }

        item(key = "hero") {
            WaterHeroCard(
                glasses = glasses,
                goal = goal,
                progress = progress,
                totalMl = totalMl,
                goalMl = goalMl,
                nextLabel = nextLabel,
                onAddGlass = onAddGlass,
                onRemoveGlass = onRemoveGlass
            )
        }

        item(key = "reminders") {
            Column {
                Kicker("REMINDERS")
                Spacer(Modifier.height(10.dp))
                WarmCard(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 2.dp)) {
                    ToggleRow(
                        title = "Water reminders",
                        description = "Get a gentle notification at set times.",
                        checked = settings.enabled,
                        onCheckedChange = toggleReminders
                    )
                    SettingsDivider()
                    StepperRow(
                        title = "Daily goal",
                        description = "Glasses each day · $goalMl ml total",
                        value = goal,
                        valueText = goal.toString(),
                        range = WaterLogic.GOAL_RANGE,
                        step = 1,
                        enabled = true,
                        valueWidth = 54.dp,
                        onChange = onGoal
                    )
                    SettingsDivider()
                    StepperRow(
                        title = "Glass size",
                        description = "Water in one glass",
                        value = settings.glassMl,
                        valueText = "${settings.glassMl} ml",
                        range = WaterLogic.GLASS_ML_RANGE,
                        step = WaterLogic.GLASS_ML_STEP,
                        enabled = true,
                        valueWidth = 66.dp,
                        onChange = onGlassMl
                    )
                    SettingsDivider()
                    StepperRow(
                        title = "First reminder",
                        description = "Start of your water window",
                        value = settings.startHour,
                        valueText = WaterLogic.formatHour(settings.startHour),
                        range = WaterLogic.START_HOUR_RANGE,
                        step = 1,
                        enabled = settings.enabled,
                        valueWidth = 56.dp,
                        onChange = onStartHour
                    )
                    SettingsDivider()
                    StepperRow(
                        title = "Last reminder",
                        description = "End of your water window",
                        value = settings.endHour,
                        valueText = WaterLogic.formatHour(settings.endHour),
                        range = WaterLogic.END_HOUR_RANGE,
                        step = 1,
                        enabled = settings.enabled,
                        valueWidth = 56.dp,
                        onChange = onEndHour
                    )
                    if (settings.enabled) {
                        SettingsDivider()
                        Column(modifier = Modifier.padding(vertical = 13.dp)) {
                            Kicker("TODAY'S TIMES", fontSize = 9)
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = slots.joinToString("  ·  ") { WaterLogic.formatSlot(it) },
                                style = TextStyle(
                                    fontFamily = Manrope,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp
                                ),
                                color = InkMuted
                            )
                        }
                        if (!flags.notifications) {
                            SettingsDivider()
                            WarningRow(
                                text = "Notifications are off. Allow them to get reminders.",
                                actionLabel = "Open",
                                onClick = { ProtectionStatus.openNotificationSettings(context) }
                            )
                        }
                        if (!flags.exactAlarms) {
                            SettingsDivider()
                            WarningRow(
                                text = "Allow exact alarms so reminders arrive on time.",
                                actionLabel = "Allow",
                                onClick = { ProtectionStatus.openExactAlarmSettings(context) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WaterHeroCard(
    glasses: Int,
    goal: Int,
    progress: Float,
    totalMl: Int,
    goalMl: Int,
    nextLabel: String,
    onAddGlass: () -> Unit,
    onRemoveGlass: () -> Unit
) {
    val shape = RoundedCornerShape(34.dp)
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
                color = AquaMid.copy(alpha = 0.07f),
                radius = size.width * 0.30f,
                center = Offset(-size.width * 0.03f, size.height * 0.92f)
            )
        }
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Kicker("DAILY HYDRATION", color = Lime.copy(alpha = 0.95f), fontSize = 10)
            Spacer(Modifier.height(6.dp))
            GlassJar(
                progress = progress,
                goal = goal,
                modifier = Modifier.size(width = 230.dp, height = 272.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "$glasses of $goal glasses",
                style = TextStyle(
                    fontFamily = Fraunces,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 28.sp,
                    lineHeight = 33.sp,
                    letterSpacing = (-0.3).sp
                ),
                color = WhiteWarm,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "$totalMl ml of $goalMl ml",
                style = TextStyle(
                    fontFamily = Manrope,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp
                ),
                color = WhiteWarm.copy(alpha = 0.7f)
            )
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.08f)
            ) {
                Text(
                    text = nextLabel,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                    style = TextStyle(
                        fontFamily = Manrope,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp
                    ),
                    color = Lime.copy(alpha = 0.92f),
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onRemoveGlass,
                    enabled = glasses > 0,
                    modifier = Modifier
                        .size(56.dp)
                        .semantics { contentDescription = "Remove last glass" },
                    shape = CircleShape,
                    color = Color.Transparent,
                    contentColor = WhiteWarm,
                    border = BorderStroke(1.dp, WhiteWarm.copy(alpha = if (glasses > 0) 0.22f else 0.10f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = StillIcons.Remove,
                            contentDescription = null,
                            tint = WhiteWarm.copy(alpha = if (glasses > 0) 1f else 0.35f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Surface(
                    onClick = onAddGlass,
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp),
                    shape = RoundedCornerShape(30.dp),
                    color = Lime,
                    contentColor = ForestDeep
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = StillIcons.Add,
                            contentDescription = null,
                            tint = ForestDeep,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "I drank a glass",
                            style = TextStyle(
                                fontFamily = Manrope,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                lineHeight = 20.sp
                            ),
                            color = ForestDeep,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassJar(
    progress: Float,
    goal: Int,
    modifier: Modifier = Modifier
) {
    val fill by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "jarFill"
    )
    val waveTransition = rememberInfiniteTransition(label = "jarWave")
    val wavePhase by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing)
        ),
        label = "wavePhase"
    )
    val bubblePhase by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing)
        ),
        label = "bubblePhase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val bodyLeft = w * 0.14f
        val bodyRight = w * 0.86f
        val bodyTop = h * 0.31f
        val bodyBottom = h * 0.95f
        val bodyCorner = w * 0.12f
        val neckLeft = w * 0.32f
        val neckRight = w * 0.68f
        val neckTop = h * 0.135f
        val neckBottom = h * 0.225f

        val jarPath = Path().apply {
            moveTo(neckLeft, neckTop)
            lineTo(neckRight, neckTop)
            lineTo(neckRight, neckBottom)
            cubicTo(
                neckRight, bodyTop - h * 0.035f,
                bodyRight, bodyTop - h * 0.035f,
                bodyRight, bodyTop + h * 0.055f
            )
            lineTo(bodyRight, bodyBottom - bodyCorner)
            quadraticBezierTo(bodyRight, bodyBottom, bodyRight - bodyCorner, bodyBottom)
            lineTo(bodyLeft + bodyCorner, bodyBottom)
            quadraticBezierTo(bodyLeft, bodyBottom, bodyLeft, bodyBottom - bodyCorner)
            lineTo(bodyLeft, bodyTop + h * 0.055f)
            cubicTo(
                bodyLeft, bodyTop - h * 0.035f,
                neckLeft, bodyTop - h * 0.035f,
                neckLeft, neckBottom
            )
            close()
        }

        // Soft glow under the jar.
        drawOval(
            color = AquaMid.copy(alpha = 0.20f),
            topLeft = Offset(w * 0.20f, h * 0.925f),
            size = Size(w * 0.60f, h * 0.055f)
        )

        // Glass body.
        drawPath(jarPath, color = WhiteWarm.copy(alpha = 0.09f))

        // Water.
        val waterTopFull = bodyTop + h * 0.075f
        val waterBottom = bodyBottom - 3.dp.toPx()
        val waterTop = waterBottom - (waterBottom - waterTopFull) * fill
        if (fill > 0.004f) {
            clipPath(jarPath) {
                val waveAmp = 5.dp.toPx() * min(1f, fill * 5f + 0.25f)
                val span = bodyRight - bodyLeft
                val backWave = Path().apply {
                    moveTo(bodyLeft - 2f, waterTop + waveAmp * 0.8f)
                    val steps = 20
                    for (i in 1..steps) {
                        val x = bodyLeft - 2f + (span + 4f) * i / steps
                        val y = waterTop + waveAmp * 0.8f +
                            sin(i.toFloat() / steps * 2f * PI.toFloat() * 2f - wavePhase + 1.3f) * waveAmp * 0.7f
                        lineTo(x, y)
                    }
                    lineTo(bodyRight + 2f, waterBottom + 4f)
                    lineTo(bodyLeft - 2f, waterBottom + 4f)
                    close()
                }
                drawPath(backWave, color = AquaTop.copy(alpha = 0.55f))

                val waterPath = Path().apply {
                    moveTo(bodyLeft - 2f, waterTop)
                    val steps = 24
                    for (i in 1..steps) {
                        val x = bodyLeft - 2f + (span + 4f) * i / steps
                        val y = waterTop +
                            sin(i.toFloat() / steps * 2f * PI.toFloat() * 2f + wavePhase) * waveAmp
                        lineTo(x, y)
                    }
                    lineTo(bodyRight + 2f, waterBottom + 4f)
                    lineTo(bodyLeft - 2f, waterBottom + 4f)
                    close()
                }
                drawPath(
                    path = waterPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(AquaTop, AquaMid, AquaDeep),
                        startY = waterTop - waveAmp,
                        endY = waterBottom
                    )
                )

                // Bubbles.
                if (fill > 0.05f) {
                    val bubbleCount = 7
                    for (i in 0 until bubbleCount) {
                        val seed = (i + 1) * 0.6180339f
                        val bx = bodyLeft + span * (0.18f + 0.64f * ((seed * 7.31f) % 1f))
                        val travel = (bubblePhase + i * 0.143f) % 1f
                        val by = waterBottom - (waterBottom - waterTop - 8.dp.toPx()) * travel
                        if (by > waterTop + 6.dp.toPx()) {
                            val radius = (1.6f + (i % 3) * 0.8f).dp.toPx() *
                                (0.75f + 0.25f * sin(bubblePhase * 2f * PI.toFloat() + i))
                            drawCircle(
                                color = WhiteWarm.copy(alpha = 0.24f),
                                radius = radius,
                                center = Offset(bx, by)
                            )
                        }
                    }
                }
            }
        }

        // Measure ticks, one per glass.
        if (goal in 1..16) {
            for (i in 1 until goal) {
                val y = waterBottom - (waterBottom - waterTopFull) * (i.toFloat() / goal.toFloat())
                drawLine(
                    color = WhiteWarm.copy(alpha = 0.30f),
                    start = Offset(bodyRight - w * 0.115f, y),
                    end = Offset(bodyRight - w * 0.055f, y),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Glass outline and highlights.
        drawPath(jarPath, color = WhiteWarm.copy(alpha = 0.52f), style = Stroke(width = 2.dp.toPx()))
        drawLine(
            color = WhiteWarm.copy(alpha = 0.34f),
            start = Offset(bodyLeft + w * 0.075f, bodyTop + h * 0.11f),
            end = Offset(bodyLeft + w * 0.075f, bodyBottom - h * 0.16f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = WhiteWarm.copy(alpha = 0.18f),
            start = Offset(bodyLeft + w * 0.125f, bodyTop + h * 0.11f),
            end = Offset(bodyLeft + w * 0.125f, bodyTop + h * 0.26f),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Jar rim under the lid.
        drawRoundRect(
            color = WhiteWarm.copy(alpha = 0.32f),
            topLeft = Offset(neckLeft - w * 0.025f, neckTop - h * 0.018f),
            size = Size(neckRight - neckLeft + w * 0.05f, h * 0.032f),
            cornerRadius = CornerRadius(w * 0.025f, w * 0.025f)
        )

        // Lid.
        val lidLeft = w * 0.26f
        val lidRight = w * 0.74f
        val lidTop = h * 0.035f
        val lidBottom = h * 0.118f
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(LidLight, LidDeep), startY = lidTop, endY = lidBottom),
            topLeft = Offset(lidLeft, lidTop),
            size = Size(lidRight - lidLeft, lidBottom - lidTop),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawLine(
            color = WhiteWarm.copy(alpha = 0.38f),
            start = Offset(lidLeft + w * 0.045f, lidTop + (lidBottom - lidTop) * 0.28f),
            end = Offset(lidRight - w * 0.045f, lidTop + (lidBottom - lidTop) * 0.28f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun WarningRow(
    text: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(CoralSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = StillIcons.Notifications,
                contentDescription = null,
                tint = Coral,
                modifier = Modifier.size(15.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = TextStyle(
                fontFamily = Manrope,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 17.sp
            ),
            color = Ink
        )
        Spacer(Modifier.width(8.dp))
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(50),
            color = ParchmentDeep
        ) {
            Text(
                text = actionLabel,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                style = TextStyle(
                    fontFamily = Manrope,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                ),
                color = Forest
            )
        }
    }
}

private fun formatNext(next: LocalDateTime, now: LocalDateTime): String {
    val time = next.format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))
    return when {
        next.toLocalDate() == now.toLocalDate() -> "today at $time"
        next.toLocalDate() == now.toLocalDate().plusDays(1) -> "tomorrow at $time"
        else -> "on ${next.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))} at $time"
    }
}
