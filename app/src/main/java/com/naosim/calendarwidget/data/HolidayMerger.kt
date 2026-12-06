package com.naosim.calendarwidget.data

import java.time.LocalDate
import java.time.YearMonth

/**
 * 日本の祝日とオリジナル休日を 1 ヶ月分にマージする。
 *
 * - 対象年月に含まれる日付のみを返す。
 * - 同じ日に両方が存在する場合は名称を "元日 / 創立記念日" のように併記する。
 * - 存在しない日付 (例: 2月30日) のオリジナル休日は無視する。
 */
object HolidayMerger {

    fun merge(
        yearMonth: YearMonth,
        japaneseHolidays: Map<LocalDate, String>,
        customHolidays: List<CustomHoliday>
    ): Map<LocalDate, DayHoliday> {
        val result = sortedMapOf<LocalDate, DayHoliday>()

        japaneseHolidays.forEach { (date, name) ->
            if (YearMonth.from(date) == yearMonth) {
                result[date] = DayHoliday(name = name, isCustom = false)
            }
        }

        customHolidays.forEach { holiday ->
            if (holiday.month != yearMonth.monthValue) return@forEach
            if (holiday.year != null && holiday.year != yearMonth.year) return@forEach

            val date = runCatching {
                LocalDate.of(yearMonth.year, holiday.month, holiday.day)
            }.getOrNull() ?: return@forEach

            val existing = result[date]
            result[date] = if (existing == null) {
                DayHoliday(name = holiday.title, isCustom = true)
            } else {
                DayHoliday(name = "${existing.name} / ${holiday.title}", isCustom = true)
            }
        }

        return result
    }
}
