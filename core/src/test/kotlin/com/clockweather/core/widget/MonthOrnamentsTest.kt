package com.clockweather.core.widget

import java.time.LocalDate
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class MonthOrnamentsTest {
    @Test fun monthFollowsTheHebrewCalendar() {
        assertEquals("month_tishrei", MonthOrnaments.monthKey(LocalDate.of(2026, 9, 25)))   // 14 Tishri 5787
        assertEquals("month_kislev", MonthOrnaments.monthKey(LocalDate.of(2026, 12, 9)))    // 29 Kislev 5787
        assertEquals("month_elul", MonthOrnaments.monthKey(LocalDate.of(2026, 9, 5)))
    }

    @Test fun shabbatCandlesFridayAfternoonUntilSaturdaySunset() {
        val fri = LocalDate.of(2026, 12, 11); val sat = fri.plusDays(1)
        assertEquals("month_tevet", MonthOrnaments.key(fri, LocalTime.of(10, 0), null))
        assertEquals("shabbat_candles", MonthOrnaments.key(fri, LocalTime.of(15, 0), null))
        assertEquals("shabbat_candles", MonthOrnaments.key(sat, LocalTime.of(12, 0), LocalTime.of(16, 40)))
        assertEquals(MonthOrnaments.monthKey(sat), MonthOrnaments.key(sat, LocalTime.of(17, 0), LocalTime.of(16, 40)))
    }
}
