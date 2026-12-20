package com.clockweather.core.hebrew

import com.clockweather.core.sun.ShabbatTimes
import com.clockweather.core.sun.SunTimes
import com.clockweather.core.sun.Zmanim
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Everything the in-app day browser shows for one day (all text ready to print, language already applied). */
data class DayInfo(
    val date: LocalDate,
    val gregorian: String,
    val hebrewDate: String,
    val holidays: List<String>,
    val parsha: String?,
    val omer: String?,
    /** Candle lighting / end of Shabbat or holiday / fast start and end that apply on this day (the same lines as the widget row). */
    val times: List<String>,
    /** Sunrise, sunset, nightfall (and candle lighting on an eve) as one line, or null without a place. */
    val sun: String?,
) {
    /** A day worth listing: a holiday, a fast, Shabbat times or a special count. */
    val notable: Boolean get() = holidays.isNotEmpty() || times.isNotEmpty() || parsha != null || omer != null
}

/**
 * The day browser: describes any day (past or future) and steps through days, so the owner can look ahead at holidays, fasts and the
 * Shabbat / holiday times of any date. Pure: date, place and language are parameters.
 */
object DayBrowser {
    fun describe(date: LocalDate, lat: Double, lon: Double, zone: ZoneId, inIsrael: Boolean, hebrew: Boolean, use24h: Boolean, hasPlace: Boolean = !SunTimes.unknownPlace(lat, lon)): DayInfo {
        val loc = if (hebrew) Locale("he") else Locale.ENGLISH
        val hd = HebrewCalendar.fromGregorian(date)
        val fmt = DateTimeFormatter.ofPattern(if (hebrew) "EEEE, d בMMMM yyyy" else "EEEE, d MMMM yyyy", loc)
        val holidays = Holidays.on(date, inIsrael).filter { it.kind != HolidayKind.SHABBAT }.map { it.name(hebrew) }.distinct()
        // the weekly portion is read on Shabbat (and named on Friday); only Hebrew names exist
        val parsha = if (hebrew && date.dayOfWeek in setOf(java.time.DayOfWeek.FRIDAY, java.time.DayOfWeek.SATURDAY)) WeeklyPortion.label(date, inIsrael)?.let { "פרשת $it" } else null
        val omer = Omer.day(hd)?.let { Omer.text(it, hebrew) }
        val times = if (hasPlace) ShabbatTimes.lines(date, LocalTime.MIN, lat, lon, zone, inIsrael, hebrew, use24h) else emptyList()
        return DayInfo(date, date.format(fmt), HebrewDateFormat.full(hd, hebrew), holidays, parsha, omer, times, if (hasPlace) sunLine(date, lat, lon, zone, inIsrael, hebrew, use24h) else null)
    }

    private fun sunLine(date: LocalDate, lat: Double, lon: Double, zone: ZoneId, inIsrael: Boolean, hebrew: Boolean, use24h: Boolean): String? {
        val sun = SunTimes.compute(date, lat, lon, zone) ?: return null
        val z = Zmanim.of(date, lat, lon, zone)
        val f = DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm a", Locale.ENGLISH)
        val parts = ArrayList<String>()
        parts += (if (hebrew) "זריחה " else "Sunrise ") + f.format(sun.sunrise)
        parts += (if (hebrew) "שקיעה " else "Sunset ") + f.format(sun.sunset)
        z?.nightfall?.let { parts += (if (hebrew) "צאת הכוכבים " else "Nightfall ") + f.format(it) }
        if (z != null && Zmanim.isCandleLightingDay(date, inIsrael)) parts += (if (hebrew) "הדלקת נרות " else "Candles ") + f.format(z.candleLighting)
        return parts.joinToString(" · ")
    }

    /** The next [count] days from [from] (inclusive) that have something to show, at most [scanDays] days ahead. */
    fun upcoming(from: LocalDate, count: Int, scanDays: Int, describe: (LocalDate) -> DayInfo): List<DayInfo> =
        generateSequence(0L) { it + 1 }.take(scanDays).map { describe(from.plusDays(it)) }.filter { it.notable }.take(count).toList()

    /** Move [date] by [days] (negative = back), never outside years 1900..2200 so the Hebrew calendar maths stays valid. */
    fun shift(date: LocalDate, days: Long): LocalDate = date.plusDays(days).let { if (it.year < 1900) LocalDate.of(1900, 1, 1) else if (it.year > 2200) LocalDate.of(2200, 12, 31) else it }
}
