package com.clockweather.core.sun

import com.clockweather.core.hebrew.HolidayKind
import com.clockweather.core.hebrew.Holidays
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The times people look for around Shabbat, holidays and fasts, at one place, as ready-made lines. For Shabbat and holidays the entry (candle
 * lighting) and the end are both shown from the day before the eve (Thursday), through the eve (Friday), until the end on the day itself; for a fast
 * its start (dawn = sunrise minus 72 min; for Tisha B'Av the sunset before) and its end (sunset plus 19 min) are shown the day before and on the fast day until it ends.
 * Pure: date, time and place are parameters; empty list when nothing applies.
 */
object ShabbatTimes {
    /** Fast start = dawn: a fixed 72 minutes before sunrise (the common Israeli calendar rule; owner-confirmed 2026-12-20: 05:24 in Petah Tikva). */
    const val DAWN_MINUTES_BEFORE_SUNRISE = 72L
    /** Fast end = a fixed number of minutes after sunset (owner-confirmed 2026-12-20: 16:58 in Petah Tikva, sunset 16:39). */
    const val FAST_END_MINUTES_AFTER_SUNSET = 19L

    /** Dawn that starts a fast on [d]; null in polar places. */
    fun fastStart(d: LocalDate, lat: Double, lon: Double, zone: ZoneId): LocalTime? =
        SunTimes.compute(d, lat, lon, zone)?.sunrise?.minusMinutes(DAWN_MINUTES_BEFORE_SUNRISE)

    /** The minute a fast on [d] ends. */
    fun fastEnd(d: LocalDate, lat: Double, lon: Double, zone: ZoneId): LocalTime? =
        SunTimes.compute(d, lat, lon, zone)?.sunset?.plusMinutes(FAST_END_MINUTES_AFTER_SUNSET)

    fun lines(
        date: LocalDate, time: LocalTime, lat: Double, lon: Double, zone: ZoneId, inIsrael: Boolean, hebrew: Boolean, use24h: Boolean,
        candleMinutes: Int = Zmanim.AUTO,
    ): List<String> {
        val fmt = DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm a", Locale.ENGLISH)
        fun t(x: LocalTime?) = x?.let { fmt.format(it) }
        fun night(d: LocalDate) = SunTimes.eveningAtDepression(d, lat, lon, zone, Zmanim.NIGHTFALL_DEGREES)
        fun dayOff(d: LocalDate) = d.dayOfWeek == DayOfWeek.SATURDAY || Holidays.on(d, inIsrael).any { it.dayOff && it.kind == HolidayKind.MAJOR }
        val out = ArrayList<String>()

        // fasts: shown the day before as well as on the fast day itself; Tisha B'Av starts at the sunset before it
        val today = Holidays.on(date, inIsrael)
        val tomorrow = Holidays.on(date.plusDays(1), inIsrael)
        val fast = today.firstOrNull { it.kind == HolidayKind.FAST }
        val eveFast = tomorrow.firstOrNull { it.kind == HolidayKind.FAST }
        if (fast != null) {
            val start = if (fast.id == "tisha_bav") SunTimes.compute(date.minusDays(1), lat, lon, zone)?.sunset else fastStart(date, lat, lon, zone)
            val end = fastEnd(date, lat, lon, zone)
            if (start != null && end != null && time < end) out += "⏳ " + (if (hebrew) "תחילת הצום ${t(start)} · סיום הצום ${t(end)}" else "Fast starts ${t(start)} · ends ${t(end)}")
        } else if (eveFast != null) {
            val tisha = eveFast.id == "tisha_bav"
            val start = if (tisha) SunTimes.compute(date, lat, lon, zone)?.sunset else fastStart(date.plusDays(1), lat, lon, zone)
            val end = fastEnd(date.plusDays(1), lat, lon, zone)
            if (start != null && end != null) out += "⏳ " + (if (hebrew) "תחילת הצום ${if (tisha) "" else "מחר "}${t(start)} · סיום הצום מחר ${t(end)}" else "Fast starts ${if (tisha) "" else "tomorrow "}${t(start)} · ends tomorrow ${t(end)}")
        }

        // Shabbat / holiday: from the day before its eve until it ends, both the entry (candle lighting) and the end are shown
        fun isEve(d: LocalDate) = Zmanim.isCandleLightingDay(d, inIsrael) && !dayOff(d)
        val eve: LocalDate? = when {
            dayOff(date) -> { var first = date; while (dayOff(first.minusDays(1))) first = first.minusDays(1); first.minusDays(1) }
            isEve(date) -> date
            isEve(date.plusDays(1)) -> date.plusDays(1)
            else -> null
        }
        if (eve != null) {
            var last = eve.plusDays(1)
            while (dayOff(last.plusDays(1))) last = last.plusDays(1)
            val z = Zmanim.of(eve, lat, lon, zone, candleMinutes)
            val endT = night(last)
            val finished = last == date && endT != null && time >= endT
            if (z != null && endT != null && !finished) {
                val yomKippur = Holidays.on(eve.plusDays(1), inIsrael).any { it.id == "yom_kippur" }
                val shabbat = last.dayOfWeek == DayOfWeek.SATURDAY && Holidays.on(last, inIsrael).none { it.dayOff && it.kind == HolidayKind.MAJOR }
                val endLabel = if (yomKippur) (if (hebrew) "סיום הצום" else "Fast ends") else if (shabbat) (if (hebrew) "צאת השבת" else "Shabbat ends") else (if (hebrew) "צאת החג" else "Holiday ends")
                val portion = if (hebrew && shabbat) com.clockweather.core.hebrew.Parsha.ofShabbat(last, inIsrael)?.let { "פרשת ${com.clockweather.core.hebrew.ParshaNames.label(it)} · " } ?: "" else ""
                // the evening of a first Yom Tov day lights after nightfall (second day); any other time the entry of the whole rest period is shown
                val secondNight = dayOff(date) && Zmanim.isCandleLightingDay(date, inIsrael) && night(date)?.let { time < it } == true
                val entry = when {
                    secondNight -> if (hebrew) "הדלקת נרות אחרי ${t(night(date))}" else "Candles after ${t(night(date))}"
                    yomKippur -> if (hebrew) "תחילת הצום ${t(z.candleLighting)}" else "Fast starts ${t(z.candleLighting)}"
                    else -> if (hebrew) "הדלקת נרות ${t(z.candleLighting)}" else "Candles ${t(z.candleLighting)}"
                }
                out += portion + "🕯 " + entry + " · ✨ $endLabel ${t(endT)}"
            }
        }
        return out
    }
}
