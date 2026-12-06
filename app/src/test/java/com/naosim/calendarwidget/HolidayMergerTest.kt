package com.naosim.calendarwidget

import com.naosim.calendarwidget.data.CustomHoliday
import com.naosim.calendarwidget.data.HolidayMerger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class HolidayMergerTest {

    private val japaneseHolidays = mapOf(
        LocalDate.of(2026, 1, 1) to "元日",
        LocalDate.of(2026, 1, 12) to "成人の日",
        LocalDate.of(2026, 2, 11) to "建国記念の日"
    )

    @Test
    fun `japanese holidays are limited to the target month`() {
        val result = HolidayMerger.merge(YearMonth.of(2026, 1), japaneseHolidays, emptyList())

        assertEquals(setOf(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 12)), result.keys)
        assertEquals("元日", result[LocalDate.of(2026, 1, 1)]?.name)
        assertFalse(result[LocalDate.of(2026, 1, 1)]!!.isCustom)
    }

    @Test
    fun `same day custom holiday merges names`() {
        val custom = listOf(CustomHoliday("id-1", "創立記念日", 1, 1, null))

        val result = HolidayMerger.merge(YearMonth.of(2026, 1), japaneseHolidays, custom)

        assertEquals("元日 / 創立記念日", result[LocalDate.of(2026, 1, 1)]?.name)
        assertTrue(result[LocalDate.of(2026, 1, 1)]!!.isCustom)
    }

    @Test
    fun `yearly custom holiday applies to every year`() {
        val custom = listOf(CustomHoliday("id-1", "創立記念日", 1, 1, null))

        val result2027 = HolidayMerger.merge(YearMonth.of(2027, 1), emptyMap(), custom)

        assertEquals("創立記念日", result2027[LocalDate.of(2027, 1, 1)]?.name)
    }

    @Test
    fun `single year custom holiday only applies to the specified year`() {
        val custom = listOf(CustomHoliday("id-1", "創立記念日", 1, 1, 2026))

        val in2026 = HolidayMerger.merge(YearMonth.of(2026, 1), emptyMap(), custom)
        val in2027 = HolidayMerger.merge(YearMonth.of(2027, 1), emptyMap(), custom)

        assertEquals("創立記念日", in2026[LocalDate.of(2026, 1, 1)]?.name)
        assertTrue(in2027.isEmpty())
    }

    @Test
    fun `nonexistent recurring date is skipped`() {
        val custom = listOf(CustomHoliday("id-1", "ありえない日", 2, 30, null))

        val result = HolidayMerger.merge(YearMonth.of(2026, 2), emptyMap(), custom)

        assertTrue(result.isEmpty())
    }

    @Test
    fun `custom holiday is excluded from other months`() {
        val custom = listOf(CustomHoliday("id-1", "創立記念日", 4, 1, null))

        val result = HolidayMerger.merge(YearMonth.of(2026, 1), emptyMap(), custom)

        assertTrue(result.isEmpty())
    }
}
