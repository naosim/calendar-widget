package com.naosim.calendarwidget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.naosim.calendarwidget.data.HolidayRepository
import com.naosim.calendarwidget.ui.CustomHolidayScreen
import com.naosim.calendarwidget.ui.SettingsScreen
import com.naosim.calendarwidget.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val widgetRefreshScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 白背景でもステータスバー/ナビゲーションバーのアイコンが見えるようにする
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        val repository = HolidayRepository(applicationContext)

        // アプリ更新後にウィジェットが新しいコードで再描画されるようにする
        lifecycleScope.launch {
            WidgetUpdater.updateAll(applicationContext)
        }

        setContent {
            MaterialTheme {
                var selectedTab by rememberSaveable { mutableIntStateOf(0) }

                Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
                    Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                        TabRow(selectedTabIndex = selectedTab) {
                            Tab(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                text = { Text("オリジナル休日") }
                            )
                            Tab(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                text = { Text("設定") }
                            )
                        }
                        when (selectedTab) {
                            0 -> CustomHolidayScreen(repository)
                            else -> SettingsScreen(repository)
                        }
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // アプリを離れるときにもウィジェットを最新化する
        widgetRefreshScope.launch {
            WidgetUpdater.updateAll(applicationContext)
        }
    }
}
