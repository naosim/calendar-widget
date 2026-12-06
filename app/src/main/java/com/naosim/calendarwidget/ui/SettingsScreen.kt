package com.naosim.calendarwidget.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.naosim.calendarwidget.BuildConfig
import com.naosim.calendarwidget.data.AppSettings
import com.naosim.calendarwidget.data.HolidayRepository
import com.naosim.calendarwidget.widget.WidgetUpdater
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(repository: HolidayRepository) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var message by remember { mutableStateOf<String?>(null) }
    var updatedAt by remember { mutableStateOf<String?>(null) }
    var holidayCount by remember { mutableStateOf(0) }
    var widgetScale by remember { mutableStateOf(AppSettings(context).widgetFontScale) }

    LaunchedEffect(Unit) {
        val data = repository.loadJapaneseHolidays()
        updatedAt = data.updatedAt
        holidayCount = data.holidays.size
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("祝日データ", style = MaterialTheme.typography.titleMedium)
        Text(
            "日本の祝日データはアプリに同梱されています" +
                " (更新日: ${updatedAt?.takeIf { it.isNotBlank() } ?: "-"} / ${holidayCount}件)。" +
                "最新の祝日はアプリのアップデートで反映されます。",
            style = MaterialTheme.typography.bodySmall
        )

        message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

        Button(onClick = {
            scope.launch {
                WidgetUpdater.updateAll(context)
                message = "ウィジェットの更新を要求しました"
            }
        }) {
            Text("ウィジェットを更新")
        }

        HorizontalDivider()

        Text("表示設定", style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("月曜始まり", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "週の先頭を月曜日にします (オフで日曜始まり)",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            var mondayFirst by remember { mutableStateOf(AppSettings(context).weekStartsOnMonday) }
            Switch(
                checked = mondayFirst,
                onCheckedChange = { checked ->
                    mondayFirst = checked
                    AppSettings(context).weekStartsOnMonday = checked
                    scope.launch { WidgetUpdater.updateAll(context) }
                }
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("ウィジェットの文字サイズ", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "${(widgetScale * 100).toInt()}% (小さいウィジェットは 60〜80% 推奨)",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            TextButton(
                enabled = widgetScale > 0.6f,
                onClick = {
                    widgetScale = (widgetScale - 0.2f).coerceAtLeast(0.6f)
                    AppSettings(context).widgetFontScale = widgetScale
                    scope.launch { WidgetUpdater.updateAll(context) }
                }
            ) {
                Text("A-")
            }
            TextButton(
                enabled = widgetScale < 2.0f,
                onClick = {
                    widgetScale = (widgetScale + 0.2f).coerceAtMost(2.0f)
                    AppSettings(context).widgetFontScale = widgetScale
                    scope.launch { WidgetUpdater.updateAll(context) }
                }
            ) {
                Text("A+")
            }
        }

        HorizontalDivider()

        Text("ウィジェットについて", style = MaterialTheme.typography.titleMedium)
        Text(
            "ホーム画面に「カレンダー」ウィジェットを配置してください。" +
                "ウィジェットをタップすると月カレンダー画面が開き、＜ ＞ で月を移動できます。" +
                "日付が変わると自動で再描画されます。",
            style = MaterialTheme.typography.bodySmall
        )

        HorizontalDivider()

        Text("アプリ情報", style = MaterialTheme.typography.titleMedium)
        Text(
            "バージョン: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            "ビルド日時: ${BuildConfig.BUILD_TIME}",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
