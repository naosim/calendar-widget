package com.naosim.calendarwidget.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.naosim.calendarwidget.data.CustomHoliday
import com.naosim.calendarwidget.data.HolidayRepository
import com.naosim.calendarwidget.widget.WidgetUpdater
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

@Composable
fun CustomHolidayScreen(repository: HolidayRepository) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var holidays by remember { mutableStateOf<List<CustomHoliday>>(emptyList()) }
    var title by remember { mutableStateOf("") }
    var monthText by remember { mutableStateOf("") }
    var dayText by remember { mutableStateOf("") }
    var yearly by remember { mutableStateOf(true) }
    var yearText by remember {
        mutableStateOf(TextFieldValue(defaultYearForCustomHoliday(null, null, LocalDate.now()).toString()))
    }
    var yearEditedManually by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun reload() {
        scope.launch { holidays = repository.loadCustomHolidays() }
    }

    // 年は手編集されるまでは月・日に合わせ、未来の日付になるようデフォルトを自動更新する
    fun refreshDefaultYear(month: Int?, day: Int?) {
        if (!yearEditedManually) {
            val defaultYear = defaultYearForCustomHoliday(month, day, LocalDate.now()).toString()
            yearText = TextFieldValue(defaultYear, TextRange(defaultYear.length))
        }
    }

    LaunchedEffect(Unit) { reload() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("新しい休日を追加", style = MaterialTheme.typography.titleMedium)

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("休日名") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = monthText,
                onValueChange = {
                    val newMonthText = it.filter(Char::isDigit).take(2)
                    monthText = newMonthText
                    refreshDefaultYear(newMonthText.toIntOrNull(), dayText.toIntOrNull())
                },
                label = { Text("月") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = dayText,
                onValueChange = {
                    val newDayText = it.filter(Char::isDigit).take(2)
                    dayText = newDayText
                    refreshDefaultYear(monthText.toIntOrNull(), newDayText.toIntOrNull())
                },
                label = { Text("日") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("毎年繰り返す", modifier = Modifier.weight(1f))
            Switch(checked = yearly, onCheckedChange = { yearly = it })
        }

        if (!yearly) {
            OutlinedTextField(
                value = yearText,
                onValueChange = { newValue ->
                    val filtered = newValue.text.filter(Char::isDigit).take(4)
                    yearEditedManually = filtered.isNotEmpty()
                    yearText = newValue.copy(
                        text = filtered,
                        selection = TextRange(newValue.selection.start.coerceIn(0, filtered.length))
                    )
                },
                label = { Text("年 (例: 2026)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().onFocusChanged { focusState ->
                    // 初期表示のデフォルト値をそのままタイプできるよう全選択し、空にされたらデフォルトに戻す
                    if (focusState.isFocused) {
                        yearText = yearText.copy(selection = TextRange(0, yearText.text.length))
                    } else if (yearText.text.isEmpty()) {
                        yearEditedManually = false
                        refreshDefaultYear(monthText.toIntOrNull(), dayText.toIntOrNull())
                    }
                }
            )
        }

        errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        Button(
            onClick = {
                val month = monthText.toIntOrNull()
                val day = dayText.toIntOrNull()
                // 年が空のとき (編集で消した直後など) はデフォルト値を使う
                val year = if (yearly) null
                else yearText.text.toIntOrNull() ?: defaultYearForCustomHoliday(month, day, LocalDate.now())

                errorMessage = when {
                    title.isBlank() -> "休日名を入力してください"
                    month == null || month !in 1..12 -> "月は 1〜12 で入力してください"
                    day == null || day !in 1..31 -> "日は 1〜31 で入力してください"
                    else -> validateDay(month, day, year)
                }

                if (errorMessage == null && month != null && day != null) {
                    val holiday = CustomHoliday(
                        id = UUID.randomUUID().toString(),
                        title = title.trim(),
                        month = month,
                        day = day,
                        year = year
                    )
                    scope.launch {
                        repository.addCustomHoliday(holiday)
                        WidgetUpdater.updateAll(context)
                        title = ""
                        monthText = ""
                        dayText = ""
                        yearEditedManually = false
                        refreshDefaultYear(null, null)
                        reload()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("追加")
        }

        HorizontalDivider()

        Text("登録済みの休日", style = MaterialTheme.typography.titleMedium)

        if (holidays.isEmpty()) {
            Text("まだ登録されていません", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        holidays.sortedWith(compareBy({ it.month }, { it.day }, { it.title })).forEach { holiday ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(holiday.title, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "${holiday.month}月${holiday.day}日 " +
                                (holiday.year?.let { "${it}年のみ" } ?: "毎年"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        scope.launch {
                            repository.deleteCustomHoliday(holiday.id)
                            WidgetUpdater.updateAll(context)
                            reload()
                        }
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "削除")
                    }
                }
            }
        }
    }
}

/**
 * 年入力のデフォルト値を決める。
 * 月・日が揃っていれば、その日付が現在より未来になる最初の年を返す
 * (今年の日付が今日以前なら翌年)。月・日が未入力・不正な場合は今年を返す。
 */
internal fun defaultYearForCustomHoliday(month: Int?, day: Int?, today: LocalDate): Int {
    if (month == null || day == null || month !in 1..12 || day !in 1..31) return today.year

    val candidateYear = if (month > today.monthValue ||
        (month == today.monthValue && day > today.dayOfMonth)
    ) {
        today.year
    } else {
        today.year + 1
    }

    // 2月29日など候補年に存在しない日は、有効な年まで進める。
    // どの年にも存在しない組み合わせ (4月31日など) は候補年を返し、入力時検証でエラーにする。
    for (offset in 0..4) {
        val year = candidateYear + offset
        if (day <= YearMonth.of(year, month).lengthOfMonth()) return year
    }
    return candidateYear
}

/** 指定年月に存在する日かどうかを検証する (毎年繰り返しはうるう年基準)。 */
private fun validateDay(month: Int, day: Int, year: Int?): String? {
    val effectiveYear = year ?: 2024
    return if (day > YearMonth.of(effectiveYear, month).lengthOfMonth()) {
        "${month}月に ${day}日は存在しません"
    } else {
        null
    }
}
