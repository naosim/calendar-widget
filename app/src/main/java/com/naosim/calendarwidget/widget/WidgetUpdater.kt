package com.naosim.calendarwidget.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager

/** 配置されている全カレンダーウィジェットを再描画する。 */
object WidgetUpdater {
    suspend fun updateAll(context: Context) {
        val manager = GlanceAppWidgetManager(context)
        manager.getGlanceIds(CalendarWidget::class.java).forEach { glanceId ->
            CalendarWidget().update(context, glanceId)
        }
    }
}
