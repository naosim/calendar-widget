package com.naosim.calendarwidget.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import java.time.DayOfWeek

/** アプリ全体の表示設定。 */
class AppSettings(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** true のとき週の先頭を月曜にする (既定: 日曜始まり)。 */
    var weekStartsOnMonday: Boolean
        get() = prefs.getBoolean(KEY_WEEK_STARTS_MONDAY, false)
        set(value) {
            prefs.edit().putBoolean(KEY_WEEK_STARTS_MONDAY, value).apply()
        }

    /** 月カレンダー画面の文字サイズ倍率 (0.8 〜 1.6)。 */
    var monthViewFontScale: Float
        get() = prefs.getFloat(KEY_MONTH_VIEW_FONT_SCALE, 1.0f)
        set(value) {
            prefs.edit().putFloat(KEY_MONTH_VIEW_FONT_SCALE, value.coerceIn(0.8f, 1.6f)).apply()
        }

    /** ウィジェットの文字サイズ倍率 (0.6 〜 2.0)。 */
    var widgetFontScale: Float
        get() = prefs.getFloat(KEY_WIDGET_FONT_SCALE, 0.8f)
        set(value) {
            prefs.edit().putFloat(KEY_WIDGET_FONT_SCALE, value.coerceIn(0.6f, 2.0f)).apply()
        }

    companion object {
        private const val PREFS_NAME = "app_settings"
        private const val KEY_WEEK_STARTS_MONDAY = "week_starts_monday"
        private const val KEY_MONTH_VIEW_FONT_SCALE = "month_view_font_scale"
        private const val KEY_WIDGET_FONT_SCALE = "widget_font_scale"
    }
}

val SundayRed = Color(0xFFD32F2F)
val SaturdayBlue = Color(0xFF1976D2)
val WeekdayGray = Color(0xFF222222)

/** 週の先頭が月曜かどうかで、左から並べる曜日の順序を返す。 */
fun weekDayOrder(mondayFirst: Boolean): List<DayOfWeek> =
    if (mondayFirst) {
        listOf(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY
        )
    } else {
        listOf(
            DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY
        )
    }

fun dayOfWeekLabel(day: DayOfWeek): String = when (day) {
    DayOfWeek.SUNDAY -> "日"
    DayOfWeek.MONDAY -> "月"
    DayOfWeek.TUESDAY -> "火"
    DayOfWeek.WEDNESDAY -> "水"
    DayOfWeek.THURSDAY -> "木"
    DayOfWeek.FRIDAY -> "金"
    DayOfWeek.SATURDAY -> "土"
}

fun dayOfWeekColor(day: DayOfWeek): Color = when (day) {
    DayOfWeek.SUNDAY -> SundayRed
    DayOfWeek.SATURDAY -> SaturdayBlue
    else -> WeekdayGray
}
