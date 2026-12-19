package com.still.studytimer

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.still.studytimer.data.TimerStatus
import com.still.studytimer.ui.StudyApp
import com.still.studytimer.ui.theme.Parchment
import com.still.studytimer.water.WaterNotifications
import com.still.studytimer.water.WaterReminderScheduler

class MainActivity : ComponentActivity() {

    private val viewModel: TimerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                Parchment.toArgb(),
                Parchment.toArgb()
            )
        )
        handleIntent(intent)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val running = state.timer.status == TimerStatus.RUNNING
            DisposableEffect(running) {
                if (running) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose {
                    if (running) {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }
            }
            StudyApp(viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val openWater = intent.getStringExtra(WaterNotifications.EXTRA_OPEN_TAB) == WaterNotifications.TAB_WATER
        val logWater = intent.getBooleanExtra(WaterNotifications.EXTRA_LOG_WATER, false)
        if (!openWater && !logWater) return
        intent.removeExtra(WaterNotifications.EXTRA_OPEN_TAB)
        intent.removeExtra(WaterNotifications.EXTRA_LOG_WATER)
        if (logWater) viewModel.addWaterGlass()
        if (openWater) viewModel.requestTab(WaterNotifications.TAB_WATER)
        WaterNotifications.cancel(this)
        runCatching { WaterReminderScheduler.reschedule(this) }
    }
}
