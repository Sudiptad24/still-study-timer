package com.still.studytimer

import android.app.Application
import com.still.studytimer.water.WaterNotifications

class StillApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        WaterNotifications.ensureChannel(this)
    }
}
