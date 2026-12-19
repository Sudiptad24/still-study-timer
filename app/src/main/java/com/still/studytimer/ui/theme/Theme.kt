package com.still.studytimer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.still.studytimer.R

val Parchment = Color(0xFFF4F0E6)
val ParchmentDeep = Color(0xFFEAE3D5)
val SurfaceWarm = Color(0xFFFFFCF5)
val Ink = Color(0xFF17231E)
val InkMuted = Color(0xFF66706A)
val Forest = Color(0xFF173E35)
val ForestDeep = Color(0xFF0E2A24)
val ForestSoft = Color(0xFF1E4A3E)
val Lime = Color(0xFFD8F27D)
val LimeDeep = Color(0xFFB9D455)
val Coral = Color(0xFFE87553)
val CoralSoft = Color(0xFFF8DED5)
val Peach = Color(0xFFFFC9A8)
val Sage = Color(0xFFDDE6DA)
val Line = Color(0xFFE2DCCF)
val WhiteWarm = Color(0xFFFFFDF7)
val AquaTop = Color(0xFFB7E9F0)
val AquaMid = Color(0xFF6FC5D6)
val AquaDeep = Color(0xFF2E8CA3)
val LidLight = Color(0xFFF6E7C4)
val LidDeep = Color(0xFFCDB27A)

val ForestBrush: Brush = Brush.linearGradient(
    colors = listOf(Color(0xFF0C2821), Forest, Color(0xFF1F4B3E))
)

val Fraunces = FontFamily(
    Font(R.font.fraunces, weight = FontWeight.Medium),
    Font(R.font.fraunces, weight = FontWeight.SemiBold),
    Font(R.font.fraunces, weight = FontWeight.Bold)
)

val Manrope = FontFamily(
    Font(R.font.manrope, weight = FontWeight.Normal),
    Font(R.font.manrope, weight = FontWeight.Medium),
    Font(R.font.manrope, weight = FontWeight.SemiBold),
    Font(R.font.manrope, weight = FontWeight.Bold),
    Font(R.font.manrope, weight = FontWeight.ExtraBold)
)

private val StillColors = lightColorScheme(
    primary = Forest,
    onPrimary = WhiteWarm,
    primaryContainer = Sage,
    onPrimaryContainer = ForestDeep,
    secondary = Lime,
    onSecondary = ForestDeep,
    secondaryContainer = Lime.copy(alpha = 0.35f),
    onSecondaryContainer = ForestDeep,
    tertiary = Coral,
    onTertiary = WhiteWarm,
    background = Parchment,
    onBackground = Ink,
    surface = SurfaceWarm,
    onSurface = Ink,
    surfaceVariant = ParchmentDeep,
    onSurfaceVariant = InkMuted,
    outline = Line,
    outlineVariant = Line,
    error = Coral,
    onError = WhiteWarm
)

private val StillMaterialTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.SemiBold,
        fontSize = 44.sp,
        lineHeight = 48.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp
    ),
    titleLarge = TextStyle(
        fontFamily = Fraunces,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = Manrope,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = Manrope,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = Manrope,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = Manrope,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp
    ),
    bodySmall = TextStyle(
        fontFamily = Manrope,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = Manrope,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = Manrope,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = Manrope,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun StillTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StillColors,
        typography = StillMaterialTypography,
        content = content
    )
}
