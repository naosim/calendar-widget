package com.naosim.calendarwidget.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate

/**
 * GitHub Pages で配信される日本の祝日データ。
 * 例:
 * {
 *   "updated_at": "2026-12-01",
 *   "holidays": { "2026-01-01": "元日" }
 * }
 */
@Serializable
data class JapaneseHolidayData(
    @SerialName("updated_at") val updatedAt: String = "",
    val holidays: Map<String, String> = emptyMap()
)

/**
 * ユーザーが登録するオリジナル休日。
 * [year] が null の場合は毎年繰り返し、数値の場合は該当年のみの単発休日。
 */
@Serializable
data class CustomHoliday(
    val id: String,
    val title: String,
    val month: Int,
    val day: Int,
    val year: Int? = null
)

/** 描画用にマージされた 1 日分の休日情報。 */
data class DayHoliday(
    val name: String,
    val isCustom: Boolean
)

/** "2026-01-01" 形式のキーを [LocalDate] に変換する。不正なキーは無視する。 */
fun JapaneseHolidayData.toDateMap(): Map<LocalDate, String> =
    holidays.mapNotNull { (key, name) ->
        runCatching { LocalDate.parse(key) }.getOrNull()?.let { it to name }
    }.toMap()
