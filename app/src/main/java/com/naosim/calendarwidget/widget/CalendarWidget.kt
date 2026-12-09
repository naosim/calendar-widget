package com.naosim.calendarwidget.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.naosim.calendarwidget.BuildConfig
import com.naosim.calendarwidget.MonthViewActivity
import com.naosim.calendarwidget.data.AppSettings
import com.naosim.calendarwidget.data.DayHoliday
import com.naosim.calendarwidget.data.HolidayMerger
import com.naosim.calendarwidget.data.HolidayRepository
import com.naosim.calendarwidget.data.SaturdayBlue
import com.naosim.calendarwidget.data.SundayRed
import com.naosim.calendarwidget.data.WeekdayGray
import com.naosim.calendarwidget.data.dayOfWeekColor
import com.naosim.calendarwidget.data.dayOfWeekLabel
import com.naosim.calendarwidget.data.toDateMap
import com.naosim.calendarwidget.data.weekDayOrder
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val TodayBackground = Color(0xFFFFF59D)

class CalendarWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val yearMonth = YearMonth.now()
        val settings = AppSettings(context)
        val mondayFirst = settings.weekStartsOnMonday
        val fontScale = settings.widgetFontScale

        val repository = HolidayRepository(context)
        val japaneseHolidays = repository.loadJapaneseHolidays().toDateMap()
        val customHolidays = repository.loadCustomHolidays()
        val holidays = HolidayMerger.merge(yearMonth, japaneseHolidays, customHolidays)

        provideContent {
            CalendarContent(yearMonth, holidays, mondayFirst, fontScale)
        }
    }
}

@Composable
private fun CalendarContent(
    yearMonth: YearMonth,
    holidays: Map<LocalDate, DayHoliday>,
    mondayFirst: Boolean,
    fontScale: Float
) {
    val today = LocalDate.now()
    val context = LocalContext.current
    // 文字サイズは設定画面の値で固定する (ランチャーのサイズ情報は不安定なため使わない)
    val scale = fontScale
    // 小さい倍率では祝日名を省略する
    val showHolidayNames = scale >= 0.85f

    val weekOrder = weekDayOrder(mondayFirst)
    val leadingBlanks = weekOrder.indexOf(yearMonth.atDay(1).dayOfWeek)
    val cells: List<LocalDate?> = buildList {
        repeat(leadingBlanks) { add(null) }
        for (day in 1..yearMonth.lengthOfMonth()) add(yearMonth.atDay(day))
        while (size % 7 != 0) add(null)
    }

    // ウィジェットをタップすると月カレンダー画面を開く
    val openCalendar = actionStartActivity(Intent(context, MonthViewActivity::class.java))

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Color.White))
            .padding((6 * scale).dp)
            .clickable(openCalendar)
    ) {
        // ヘッダー: YYYY年 M月
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Vertical.CenterVertically) {
            Box(modifier = GlanceModifier.defaultWeight(), contentAlignment = Alignment.Center) {
                Text(
                    text = "${yearMonth.year}年 ${yearMonth.monthValue}月",
                    style = TextStyle(
                        color = ColorProvider(WeekdayGray),
                        fontSize = (14 * scale).sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        // 曜日行
        Row(modifier = GlanceModifier.fillMaxWidth().padding(top = 1.dp)) {
            weekOrder.forEach { day ->
                Box(modifier = GlanceModifier.defaultWeight(), contentAlignment = Alignment.Center) {
                    Text(
                        text = dayOfWeekLabel(day),
                        style = TextStyle(
                            color = ColorProvider(dayOfWeekColor(day)),
                            fontSize = (10 * scale).sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        // 日付グリッド (7列 × 最大6行)
        cells.chunked(7).forEach { week ->
            Row(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                week.forEach { date ->
                    Box(
                        modifier = GlanceModifier.defaultWeight().fillMaxHeight().padding((1 * scale).dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (date != null) {
                            DayCell(
                                date = date,
                                holiday = holidays[date],
                                isToday = date == today,
                                scale = scale,
                                showHolidayName = showHolidayNames
                            )
                        }
                    }
                }
            }
        }

        // バージョン・最終更新時刻 (インストール/再描画確認用)
        Row(modifier = GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.Horizontal.End) {
            Text(
                text = "v${BuildConfig.VERSION_NAME} ${LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))}",
                style = TextStyle(color = ColorProvider(Color(0xFFAAAAAA)), fontSize = 5.sp)
            )
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    holiday: DayHoliday?,
    isToday: Boolean,
    scale: Float,
    showHolidayName: Boolean
) {
    val isSunday = date.dayOfWeek == DayOfWeek.SUNDAY
    val isSaturday = date.dayOfWeek == DayOfWeek.SATURDAY

    val textColor = when {
        holiday != null || isSunday -> SundayRed
        isSaturday -> SaturdayBlue
        else -> WeekdayGray
    }
    val isBold = holiday != null || isToday

    // RemoteViews は再適用時に前回のプロパティをリセットしない (Glance の modifier 削除は不可) ため、
    // 今日でない日も背景を明示しないと前日のハイライトが消えず蓄積する (#1)
    val cellModifier = GlanceModifier
        .fillMaxSize()
        .background(ColorProvider(if (isToday) TodayBackground else Color.Transparent))

    Box(modifier = cellModifier, contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.Horizontal.CenterHorizontally) {
            Text(
                text = "${date.dayOfMonth}",
                style = TextStyle(
                    color = ColorProvider(textColor),
                    fontSize = (12 * scale).sp,
                    fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal
                )
            )
            if (holiday != null && showHolidayName) {
                Text(
                    text = holiday.name,
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(SundayRed),
                        fontSize = (7 * scale).sp
                    )
                )
            }
        }
    }
}
