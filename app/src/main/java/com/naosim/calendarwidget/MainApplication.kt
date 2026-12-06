package com.naosim.calendarwidget

import android.app.Application
import com.naosim.calendarwidget.sync.WidgetRefreshScheduler

class MainApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        WidgetRefreshScheduler.scheduleDailyWidgetRefresh(this)
    }
}
