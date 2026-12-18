package com.still.studytimer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.still.studytimer.data.AppState
import com.still.studytimer.domain.DayFocus
import com.still.studytimer.domain.StudyLogic
import com.still.studytimer.domain.TagFocus
import com.still.studytimer.ui.theme.Coral
import com.still.studytimer.ui.theme.Forest
import com.still.studytimer.ui.theme.ForestBrush
import com.still.studytimer.ui.theme.Fraunces
import com.still.studytimer.ui.theme.Ink
import com.still.studytimer.ui.theme.InkMuted
import com.still.studytimer.ui.theme.Lime
import com.still.studytimer.ui.theme.Manrope
import com.still.studytimer.ui.theme.ParchmentDeep
import com.still.studytimer.ui.theme.Sage
import com.still.studytimer.ui.theme.WhiteWarm
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

@Composable
fun StatsScreen(
    state: AppState,
    onGoFocus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now() }
    val zone = remember { ZoneId.systemDefault() }
    val weekly = remember(state.sessions, today) {
        StudyLogic.lastSevenDays(state.sessions, today, zone)
    }
    val weekTotal = weekly.sumOf { it.minutes }
    val weekSessions = weekly.sumOf { it.sessions }
    val streak = remember(state.sessions, today) {
        StudyLogic.currentStreak(state.sessions, today, zone)
    }
    val totalMinutes = remember(state.sessions) {
        StudyLogic.totalFocusMinutes(state.sessions)
    }
    val tagBreakdown = remember(state.sessions, today) {
        StudyLogic.tagSummary(state.sessions, today, zone)
    }
    val targetMinutes = state.settings.dailyGoalSessions * state.settings.focusMinutes

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "header") {
            Column {
                Text(
                    text = "Your rhythm.",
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
                    text = "A quiet look at your last seven days.",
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

        item(key = "weekHero") {
            WeeklyHeroCard(
                weekTotal = weekTotal,
                weekSessions = weekSessions,
                streak = streak,
                totalMinutes = totalMinutes
            )
        }

        item(key = "chart") {
            WeeklyChartCard(weekly = weekly, targetMinutes = targetMinutes)
        }

        item(key = "tags") {
            if (tagBreakdown.isNotEmpty()) {
                TagBreakdownCard(tags = tagBreakdown)
            }
        }

        item(key = "note") {
            if (weekSessions == 0) {
                WarmCard(onClick = onGoFocus, contentPadding = PaddingValues(18.dp)) {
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
                                imageVector = StillIcons.AutoAwesome,
                                contentDescription = null,
                                tint = Forest,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Start your first session",
                                style = TextStyle(
                                    fontFamily = Manrope,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    lineHeight = 21.sp
                                ),
                                color = Ink
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "Finish one focus block and your week will start to take shape here.",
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
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(ParchmentDeep),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = StillIcons.ArrowForward,
                                contentDescription = null,
                                tint = Ink,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            } else {
                val insight = when {
                    streak >= 3 ->
                        "You've shown up $streak days in a row. Quiet consistency adds up."
                    weekSessions >= state.settings.dailyGoalSessions * 3 ->
                        "$weekSessions sessions this week. Your study rhythm is taking shape."
                    else ->
                        "${StudyLogic.formatMinutesTotal(weekTotal)} focused this week. One more session keeps the rhythm going."
                }
                WarmCard(contentPadding = PaddingValues(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Sage),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = StillIcons.AutoAwesome,
                                contentDescription = null,
                                tint = Forest,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Kicker("A NOTE FOR YOU", fontSize = 10)
                            Spacer(Modifier.height(5.dp))
                            Text(
                                text = insight,
                                style = TextStyle(
                                    fontFamily = Fraunces,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 18.sp,
                                    lineHeight = 24.sp
                                ),
                                color = Ink
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TagBreakdownCard(tags: List<TagFocus>) {
    val maxMinutes = tags.maxOfOrNull { it.minutes }?.coerceAtLeast(1) ?: 1
    WarmCard(contentPadding = PaddingValues(20.dp)) {
        Kicker("LAST 7 DAYS BY TAG")
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Where your focus went",
            style = TextStyle(
                fontFamily = Fraunces,
                fontWeight = FontWeight.SemiBold,
                fontSize = 24.sp,
                lineHeight = 29.sp,
                letterSpacing = (-0.2).sp
            ),
            color = Ink
        )
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            tags.forEach { item ->
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.tag,
                            modifier = Modifier.weight(1f),
                            style = TextStyle(
                                fontFamily = Manrope,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                lineHeight = 18.sp
                            ),
                            color = Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${StudyLogic.formatMinutesTotal(item.minutes)} · ${item.sessions}×",
                            style = TextStyle(
                                fontFamily = Manrope,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            ),
                            color = InkMuted,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(ParchmentDeep)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(
                                    (item.minutes.toFloat() / maxMinutes.toFloat()).coerceIn(0.04f, 1f)
                                )
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(if (item.tag == "General") Forest else Coral)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyHeroCard(
    weekTotal: Int,
    weekSessions: Int,
    streak: Int,
    totalMinutes: Int
) {
    val shape = RoundedCornerShape(32.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = Forest.copy(alpha = 0.24f),
                spotColor = Forest.copy(alpha = 0.32f)
            )
            .clip(shape)
            .background(ForestBrush)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val hairline = 1.dp.toPx()
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = size.width * 0.46f,
                center = Offset(size.width * 1.0f, -size.height * 0.12f),
                style = Stroke(width = hairline)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.04f),
                radius = size.width * 0.33f,
                center = Offset(size.width * 1.0f, -size.height * 0.12f),
                style = Stroke(width = hairline)
            )
            drawCircle(
                color = Lime.copy(alpha = 0.05f),
                radius = size.width * 0.2f,
                center = Offset(-size.width * 0.04f, size.height * 0.96f)
            )
        }
        Column(modifier = Modifier.padding(22.dp)) {
            Kicker("THIS WEEK", color = Lime)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = StudyLogic.formatMinutesTotal(weekTotal),
                    style = TextStyle(
                        fontFamily = Fraunces,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 46.sp,
                        lineHeight = 50.sp,
                        letterSpacing = (-1).sp
                    ),
                    color = WhiteWarm,
                    maxLines = 1
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "focused",
                    modifier = Modifier.padding(bottom = 7.dp),
                    style = TextStyle(
                        fontFamily = Manrope,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        lineHeight = 17.sp
                    ),
                    color = WhiteWarm.copy(alpha = 0.6f)
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroMini(
                    label = "SESSIONS",
                    value = weekSessions.toString(),
                    modifier = Modifier.weight(1f)
                )
                HeroDivider()
                HeroMini(
                    label = "STREAK",
                    value = streak.toString(),
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                )
                HeroDivider()
                HeroMini(
                    label = "ALL TIME",
                    value = StudyLogic.formatMinutesTotal(totalMinutes),
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun HeroMini(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = Manrope,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                lineHeight = 12.sp,
                letterSpacing = 1.sp
            ),
            color = WhiteWarm.copy(alpha = 0.55f),
            maxLines = 1
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = value,
            style = TextStyle(
                fontFamily = Manrope,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                lineHeight = 20.sp
            ),
            color = WhiteWarm,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HeroDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(30.dp)
            .background(Color.White.copy(alpha = 0.12f))
    )
}

@Composable
private fun WeeklyChartCard(weekly: List<DayFocus>, targetMinutes: Int) {
    val maxValue = maxOf(
        weekly.maxOfOrNull { it.minutes } ?: 0,
        targetMinutes,
        30
    )
    val targetFraction = targetMinutes.toFloat() / maxValue.toFloat()
    val plotHeight = 128.dp

    WarmCard(contentPadding = PaddingValues(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Kicker("LAST 7 DAYS")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Focus minutes",
                    style = TextStyle(
                        fontFamily = Fraunces,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 24.sp,
                        lineHeight = 29.sp,
                        letterSpacing = (-0.2).sp
                    ),
                    color = Ink
                )
            }
            Text(
                text = "${StudyLogic.formatMinutesTotal(weekly.sumOf { it.minutes })} total",
                style = TextStyle(
                    fontFamily = Manrope,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                ),
                color = InkMuted
            )
        }

        Spacer(Modifier.height(18.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(plotHeight + 10.dp)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val top = 10.dp.toPx()
                val plotPx = size.height - top
                val y = top + plotPx * (1f - targetFraction.coerceIn(0f, 1f))
                drawLine(
                    color = Ink.copy(alpha = 0.24f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(5.dp.toPx(), 4.dp.toPx()),
                        0f
                    )
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                weekly.forEachIndexed { index, day ->
                    val isToday = index == weekly.lastIndex
                    val barHeight = if (day.minutes <= 0) {
                        5.dp
                    } else {
                        (plotHeight * (day.minutes.toFloat() / maxValue.toFloat()))
                            .coerceAtLeast(8.dp)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(barHeight)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 10.dp,
                                        topEnd = 10.dp,
                                        bottomStart = 6.dp,
                                        bottomEnd = 6.dp
                                    )
                                )
                                .background(
                                    when {
                                        day.minutes <= 0 -> ParchmentDeep
                                        isToday -> Coral
                                        else -> Forest
                                    }
                                )
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            weekly.forEachIndexed { index, day ->
                val isToday = index == weekly.lastIndex
                val dayLabel = if (isToday) {
                    "Today"
                } else {
                    day.date.dayOfWeek
                        .getDisplayName(JavaTextStyle.SHORT, Locale.getDefault())
                        .take(3)
                }
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = dayLabel,
                        style = TextStyle(
                            fontFamily = Manrope,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 10.sp,
                            lineHeight = 13.sp
                        ),
                        color = if (isToday) Ink else InkMuted,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Coral)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Today",
                style = TextStyle(
                    fontFamily = Manrope,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                ),
                color = InkMuted
            )
            Spacer(Modifier.width(16.dp))
            Canvas(
                modifier = Modifier
                    .width(18.dp)
                    .height(2.dp)
            ) {
                drawLine(
                    color = Ink.copy(alpha = 0.35f),
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(4.dp.toPx(), 3.dp.toPx()),
                        0f
                    )
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Daily goal · $targetMinutes min",
                style = TextStyle(
                    fontFamily = Manrope,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                ),
                color = InkMuted
            )
        }
    }
}
