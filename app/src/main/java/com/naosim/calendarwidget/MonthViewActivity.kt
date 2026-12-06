package com.naosim.calendarwidget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.naosim.calendarwidget.data.AppSettings
import com.naosim.calendarwidget.data.DayHoliday
import com.naosim.calendarwidget.data.HolidayRepository
import com.naosim.calendarwidget.data.SaturdayBlue
import com.naosim.calendarwidget.data.SundayRed
import com.naosim.calendarwidget.data.WeekdayGray
import com.naosim.calendarwidget.data.dayOfWeekColor
import com.naosim.calendarwidget.data.dayOfWeekLabel
import com.naosim.calendarwidget.data.weekDayOrder
import com.naosim.calendarwidget.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

private val TodayBackground = Color(0xFFFFF59D)

/** ウィジェットから開く月カレンダー画面。 */
class MonthViewActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 白背景でもステータスバー/ナビゲーションバーのアイコンが見えるようにする
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        val repository = HolidayRepository(applicationContext)

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    MonthCalendarScreen(repository)
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // 画面を離れるときにウィジェットを最新化する
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            WidgetUpdater.updateAll(applicationContext)
        }
    }
}

@Composable
private fun MonthCalendarScreen(repository: HolidayRepository) {
    var yearMonth by remember { mutableStateOf(YearMonth.now()) }
    var holidays by remember { mutableStateOf<Map<LocalDate, DayHoliday>>(emptyMap()) }
    val context = LocalContext.current
    val mondayFirst = remember { AppSettings(context).weekStartsOnMonday }
    val weekOrder = weekDayOrder(mondayFirst)
    var fontScale by remember { mutableStateOf(AppSettings(context).monthViewFontScale) }

    LaunchedEffect(yearMonth) {
        holidays = repository.holidaysForMonth(yearMonth)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {

        // ヘッダー: ＜ YYYY年 M月 ＞
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { yearMonth = yearMonth.minusMonths(1) }) {
                Text("＜", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                text = "${yearMonth.year}年 ${yearMonth.monthValue}月",
                modifier = Modifier
                    .weight(1f)
                    .clickable { yearMonth = YearMonth.now() },
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = { yearMonth = yearMonth.plusMonths(1) }) {
                Text("＞", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }

        // 文字サイズ変更
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            TextButton(
                enabled = fontScale > 0.8f,
                onClick = {
                    fontScale = (fontScale - 0.2f).coerceAtLeast(0.8f)
                    AppSettings(context).monthViewFontScale = fontScale
                }
            ) {
                Text("A-", fontSize = 14.sp)
            }
            Text(
                text = "文字サイズ ${(fontScale * 100).toInt()}%",
                fontSize = 12.sp
            )
            TextButton(
                enabled = fontScale < 1.6f,
                onClick = {
                    fontScale = (fontScale + 0.2f).coerceAtMost(1.6f)
                    AppSettings(context).monthViewFontScale = fontScale
                }
            ) {
                Text("A+", fontSize = 14.sp)
            }
        }

        // 曜日行
        Row(modifier = Modifier.fillMaxWidth()) {
            weekOrder.forEach { day ->
                Text(
                    text = dayOfWeekLabel(day),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = (12 * fontScale).sp,
                    fontWeight = FontWeight.Bold,
                    color = dayOfWeekColor(day)
                )
            }
        }

        // 日付グリッド
        val today = LocalDate.now()
        val leadingBlanks = weekOrder.indexOf(yearMonth.atDay(1).dayOfWeek)
        val cells: List<LocalDate?> = buildList {
            repeat(leadingBlanks) { add(null) }
            for (day in 1..yearMonth.lengthOfMonth()) add(yearMonth.atDay(day))
            while (size % 7 != 0) add(null)
        }

        cells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                week.forEach { date ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                        if (date != null) {
                            DayCell(
                                date = date,
                                holiday = holidays[date],
                                isToday = date == today,
                                fontScale = fontScale
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, holiday: DayHoliday?, isToday: Boolean, fontScale: Float) {
    val isSunday = date.dayOfWeek == DayOfWeek.SUNDAY
    val isSaturday = date.dayOfWeek == DayOfWeek.SATURDAY

    val textColor = when {
        holiday != null || isSunday -> SundayRed
        isSaturday -> SaturdayBlue
        else -> WeekdayGray
    }
    val isBold = holiday != null || isToday

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp),
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .height((24 * fontScale).dp)
                .then(
                    if (isToday) {
                        Modifier
                            .background(TodayBackground, CircleShape)
                            .padding(horizontal = (10 * fontScale).dp, vertical = 2.dp)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${date.dayOfMonth}",
                fontSize = (14 * fontScale).sp,
                color = textColor,
                fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal
            )
        }
        if (holiday != null) {
            Text(
                text = holiday.name,
                fontSize = (9 * fontScale).sp,
                color = if (holiday.isCustom && !isSunday) MaterialTheme.colorScheme.primary else SundayRed,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}
