package com.naosim.calendarwidget.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class CustomHolidayDefaultYearTest {

    // 2026-12-12 (土) を「今日」として固定する
    private val today = LocalDate.of(2026, 12, 12)

    @Test
    fun `month and day not entered falls back to current year`() {
        assertEquals(2026, defaultYearForCustomHoliday(null, null, today))
        assertEquals(2026, defaultYearForCustomHoliday(12, null, today))
        assertEquals(2026, defaultYearForCustomHoliday(null, 25, today))
    }

    @Test
    fun `invalid month or day falls back to current year`() {
        assertEquals(2026, defaultYearForCustomHoliday(13, 1, today))
        assertEquals(2026, defaultYearForCustomHoliday(0, 1, today))
        assertEquals(2026, defaultYearForCustomHoliday(1, 0, today))
        assertEquals(2026, defaultYearForCustomHoliday(1, 32, today))
    }

    @Test
    fun `future date this year uses current year`() {
        assertEquals(2026, defaultYearForCustomHoliday(12, 25, today))
        assertEquals(2026, defaultYearForCustomHoliday(12, 13, today))
    }

    @Test
    fun `today or past date uses next year so the date is in the future`() {
        assertEquals(2027, defaultYearForCustomHoliday(12, 12, today))
        assertEquals(2027, defaultYearForCustomHoliday(12, 11, today))
        assertEquals(2027, defaultYearForCustomHoliday(1, 1, today))
    }

    @Test
    fun `feb 29 advances to the next leap year`() {
        // 2026-12-12 時点では候補は 2027 年だが 2月29日が存在しないため 2028 年になる
        assertEquals(2028, defaultYearForCustomHoliday(2, 29, today))
        // 2027-06-01 時点: 候補 2028 年に 2月29日が存在する
        assertEquals(2028, defaultYearForCustomHoliday(2, 29, LocalDate.of(2027, 6, 1)))
    }

    @Test
    fun `nonexistent month-day combination returns candidate year`() {
        // 4月31日はどの年にも存在しないため候補年のまま返し、入力時検証でエラーにする
        assertEquals(2027, defaultYearForCustomHoliday(4, 31, today))
    }
}
