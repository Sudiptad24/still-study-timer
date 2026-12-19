package com.still.studytimer.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * A compact, local icon set. Keeping these as simple vectors avoids pulling in
 * the very large extended Material icon library and keeps the APK small.
 */
object StillIcons {

    val Add: ImageVector = icon(
        "Add",
        "M19,13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z"
    )

    val Remove: ImageVector = icon(
        "Remove",
        "M19,13H5v-2h14v2z"
    )

    val Close: ImageVector = icon(
        "Close",
        "M19,6.41L17.59,5 12,10.59 6.41,5 5,6.41 10.59,12 5,17.59 6.41,19 12,13.41 17.59,19 19,17.59 13.41,12z"
    )

    val Check: ImageVector = icon(
        "Check",
        "M9,16.17L4.83,12l-1.42,1.41L9,19 21,7l-1.41,-1.41z"
    )

    val PlayArrow: ImageVector = icon(
        "PlayArrow",
        "M8,5v14l11,-7z"
    )

    val Pause: ImageVector = icon(
        "Pause",
        "M6,19h4V5H6v14zM14,5v14h4V5h-4z"
    )

    val ChevronRight: ImageVector = icon(
        "ChevronRight",
        "M10,6L8.59,7.41 13.17,12l-4.58,4.59L10,18l6,-6z"
    )

    val ArrowForward: ImageVector = icon(
        "ArrowForward",
        "M12,4l-1.41,1.41L16.17,11H4v2h12.17l-5.58,5.59L12,20l8,-8z"
    )

    val ArrowBack: ImageVector = icon(
        "ArrowBack",
        "M20,11H7.83l5.59,-5.59L12,4l-8,8 8,8 1.41,-1.41L7.83,13H20v-2z"
    )

    val DeleteOutline: ImageVector = icon(
        "Delete",
        "M7,19c0,1.1 0.9,2 2,2h6c1.1,0 2,-0.9 2,-2V7H7v12zM16.5,4l-1,-1h-5l-1,1H6v2h12V4z"
    )

    val FileUpload: ImageVector = icon(
        "FileUpload",
        "M9,16h6v-6h4l-7,-7 -7,7h4zM5,18h14v2H5z"
    )

    val FileDownload: ImageVector = icon(
        "FileDownload",
        "M19,9h-4V3H9v6H5l7,7 7,-7zM5,18v2h14v-2H5z"
    )

    val Lock: ImageVector = icon(
        "Lock",
        "M12,17c1.1,0 2,-0.9 2,-2s-0.9,-2 -2,-2 -2,0.9 -2,2 0.9,2 2,2zM18,8h-1V6c0,-2.76 -2.24,-5 -5,-5S7,3.24 7,6v2H6c-1.1,0 -2,0.9 -2,2v10c0,1.1 0.9,2 2,2h12c1.1,0 2,-0.9 2,-2V10c0,-1.1 -0.9,-2 -2,-2zM8.9,6c0,-1.71 1.39,-3.1 3.1,-3.1s3.1,1.39 3.1,3.1v2H8.9V6zM18,20H6V10h12v10z"
    )

    val Shield: ImageVector = icon(
        "Shield",
        "M12,1L3,5v6c0,5.55 3.84,10.74 9,12 5.16,-1.26 9,-6.45 9,-12V5l-9,-4zM12,11.99h7c-0.53,4.12 -3.28,7.79 -7,8.94V12H5V6.3l7,-3.11v8.8z"
    )

    val Block: ImageVector = icon(
        "Block",
        "M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2zM4,12c0,-4.42 3.58,-8 8,-8 1.85,0 3.55,0.63 4.9,1.69L5.69,16.9C4.63,15.55 4,13.85 4,12zM12,20c-1.85,0 -3.55,-0.63 -4.9,-1.69L18.31,7.1C19.37,8.45 20,10.15 20,12c0,4.42 -3.58,8 -8,8z"
    )

    val Apps: ImageVector = icon(
        "Apps",
        "M4,8h4V4H4v4zM10,20h4v-4h-4v4zM4,20h4v-4H4v4zM4,14h4v-4H4v4zM10,14h4v-4h-4v4zM16,4v4h4V4h-4zM10,8h4V4h-4v4zM16,14h4v-4h-4v4zM16,20h4v-4h-4v4z"
    )

    val Reels: ImageVector = icon(
        "Reels",
        "M5,3h14c1.1,0 2,0.9 2,2v14c0,1.1 -0.9,2 -2,2H5c-1.1,0 -2,-0.9 -2,-2V5c0,-1.1 0.9,-2 2,-2zM10,8v8l6,-4z",
        evenOdd = true
    )

    val WaterDrop: ImageVector = icon(
        "WaterDrop",
        "M12,2c-5.33,4.55 -8,8.48 -8,11.8 0,4.98 3.8,8.2 8,8.2s8,-3.22 8,-8.2c0,-3.32 -2.67,-7.25 -8,-11.8z"
    )

    val Notifications: ImageVector = icon(
        "Notifications",
        "M12,22c1.1,0 2,-0.9 2,-2h-4c0,1.1 0.89,2 2,2zM18,16v-5c0,-3.07 -1.64,-5.64 -4.5,-6.32V4c0,-0.83 -0.67,-1.5 -1.5,-1.5s-1.5,0.67 -1.5,1.5v0.68C7.63,5.36 6,7.92 6,11v5l-2,2v1h16v-1l-2,-2z"
    )

    val Timer: ImageVector = icon(
        "Timer",
        "M15,1H9v2h6V1zM11,14h2V8h-2v6zM19.03,7.39l1.42,-1.42c-0.43,-0.51 -0.9,-0.99 -1.41,-1.41l-1.42,1.42C16.07,4.74 14.12,4 12,4c-4.97,0 -9,4.03 -9,9s4.02,9 9,9 9,-4.03 9,-9c0,-2.12 -0.74,-4.07 -1.97,-5.61zM12,20c-3.87,0 -7,-3.13 -7,-7s3.13,-7 7,-7 7,3.13 7,7 -3.13,7 -7,7z"
    )

    val BarChart: ImageVector = icon(
        "BarChart",
        "M5,10h3.4v9H5zM10.3,5h3.4v14h-3.4zM15.6,13H19v6h-3.4z"
    )

    val Tune: ImageVector = icon(
        "Tune",
        "M3,17v2h6v-2H3zM3,5v2h10V5H3zM13,21v-2h8v-2h-8v-2h-2v6h2zM7,9v2H3v2h4v2h2V9H7zM21,13v-2H11v2h10zM15,9h2V7h4V5h-4V3h-2v6z"
    )

    val RestartAlt: ImageVector = icon(
        "RestartAlt",
        "M17.65,6.35C16.2,4.9 14.21,4 12,4c-4.42,0 -7.99,3.58 -7.99,8s3.57,8 7.99,8c3.73,0 6.84,-2.55 7.73,-6h-2.08c-0.82,2.33 -3.04,4 -5.65,4 -3.31,0 -6,-2.69 -6,-6s2.69,-6 6,-6c1.66,0 3.14,0.69 4.22,1.78L13,11h7V4l-2.35,2.35z"
    )

    val LocalFireDepartment: ImageVector = icon(
        "Flame",
        "M13.2,2C14.3,6.2 18.5,8.8 18.5,13.6C18.5,17.4 15.7,20.5 12,20.5C8.3,20.5 5.5,17.7 5.5,14C5.5,11.6 6.8,9.6 8.5,8.1C8.4,10.1 9.4,11.6 11,12C10.6,8.4 11.5,4.7 13.2,2Z"
    )

    val MenuBook: ImageVector = icon(
        "OpenBook",
        "M3,5C6,4.6 9,5.2 11,6.6L11,20C9,18.7 6,18.2 3,18.6Z M13,6.6C15,5.2 18,4.6 21,5L21,18.6C18,18.2 15,18.7 13,20Z"
    )

    val AutoAwesome: ImageVector = icon(
        "Sparkle",
        "M10,3C10.8,7.2 12.8,9.2 17,10C12.8,10.8 10.8,12.8 10,17C9.2,12.8 7.2,10.8 3,10C7.2,9.2 9.2,7.2 10,3Z M19,3C19.3,4.7 20.3,5.7 22,6C20.3,6.3 19.3,7.3 19,9C18.7,7.3 17.7,6.3 16,6C17.7,5.7 18.7,4.7 19,3Z"
    )

    private fun icon(name: String, pathData: String, evenOdd: Boolean = false): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(
            pathData = addPathNodes(pathData),
            fill = SolidColor(Color.Black),
            pathFillType = if (evenOdd) PathFillType.EvenOdd else PathFillType.NonZero
        ).build()
}
