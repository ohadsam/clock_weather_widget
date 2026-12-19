package com.clockweather.core.widget

import com.clockweather.core.hebrew.HebrewCalendar
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** The quiet corner ornament when no holiday look is active: candles from Friday afternoon to Shabbat's end, else the picture of the Hebrew month. Pure. */
object MonthOrnaments {
    fun monthKey(date: LocalDate): String {
        val m = HebrewCalendar.fromGregorian(date).month
        return "month_" + when (m) {
            1 -> "nisan"; 2 -> "iyar"; 3 -> "sivan"; 4 -> "tamuz"; 5 -> "av"; 6 -> "elul"; 7 -> "tishrei"
            8 -> "cheshvan"; 9 -> "kislev"; 10 -> "tevet"; 11 -> "shevat"; else -> "adar"
        }
    }

    /** Friday from 14:00 and Saturday until [sunset] (19:00 when unknown) show the Shabbat candles. */
    fun key(date: LocalDate, time: LocalTime, sunset: LocalTime?): String {
        val end = sunset ?: LocalTime.of(19, 0)
        val shabbat = (date.dayOfWeek == DayOfWeek.FRIDAY && time >= LocalTime.of(14, 0)) || (date.dayOfWeek == DayOfWeek.SATURDAY && time < end)
        return if (shabbat) "shabbat_candles" else monthKey(date)
    }
}
