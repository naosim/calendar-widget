package com.naosim.calendarwidget.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.naosim.calendarwidget.widget.WidgetUpdater
import java.util.concurrent.TimeUnit

/**
 * 毎日ウィジェットを再描画するワーカー。
 *
 * ACTION_DATE_CHANGED は Android 8 以降マニフェスト登録のレシーバーに配信されないため、
 * 「今日」のハイライトが日付をまたいでも正しく表示されるようにする保険。
 */
class DailyWidgetRefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        WidgetUpdater.updateAll(applicationContext)
        return Result.success()
    }

    companion object {
        const val UNIQUE_WORK_NAME = "daily_widget_refresh"
    }
}

object WidgetRefreshScheduler {

    /** 日付変更の取りこぼし対策として、毎日 1 回ウィジェットを再描画する。 */
    fun scheduleDailyWidgetRefresh(context: Context) {
        val request = PeriodicWorkRequestBuilder<DailyWidgetRefreshWorker>(24, TimeUnit.HOURS)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            DailyWidgetRefreshWorker.UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
