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
 * The times people look for around Shabbat, holidays and fasts, at one place, as ready-made lines:
 * candle lighting and the end of Shabbat / the holiday (from Wednesday until it ends), and for a fast its start (dawn, 16.1 degrees; for Tisha B'Av and
 * Yom Kippur the evening before) and its end (nightfall). Pure: date, time and place are parameters; empty list when nothing applies.
 */
object ShabbatTimes {
    const val DAWN_DEGREES = 16.1

    fun lines(
        date: LocalDate, time: LocalTime, lat: Double, lon: Double, zone: ZoneId, inIsrael: Boolean, hebrew: Boolean, use24h: Boolean,
        candleMinutes: Int = Zmanim.AUTO,
    ): List<String> {
        val fmt = DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm a", Locale.ENGLISH)
        fun t(x: LocalTime?) = x?.let { fmt.format(it) }
        fun night(d: LocalDate) = SunTimes.eveningAtDepression(d, lat, lon, zone, Zmanim.NIGHTFALL_DEGREES)
        fun dayOff(d: LocalDate) = d.dayOfWeek == DayOfWeek.SATURDAY || Holidays.on(d, inIsrael).any { it.dayOff && it.kind == HolidayKind.MAJOR }
        val out = ArrayList<String>()

        // fasts: the fast day itself; Tisha B'Av also the day before (it starts at sunset)
        val today = Holidays.on(date, inIsrael)
        val tomorrow = Holidays.on(date.plusDays(1), inIsrael)
        val fast = today.firstOrNull { it.kind == HolidayKind.FAST }
        val eveFast = tomorrow.firstOrNull { it.id == "tisha_bav" }
        if (fast != null) {
            val start = if (fast.id == "tisha_bav") SunTimes.compute(date.minusDays(1), lat, lon, zone)?.sunset else SunTimes.morningAtDepression(date, lat, lon, zone, DAWN_DEGREES)
            val end = night(date)
            if (start != null && end != null && time < end) out += "⏳ " + (if (hebrew) "תחילת הצום ${t(start)} · סיום הצום ${t(end)}" else "Fast starts ${t(start)} · ends ${t(end)}")
        } else if (eveFast != null) {
            val start = SunTimes.compute(date, lat, lon, zone)?.sunset
            val end = night(date.plusDays(1))
            if (start != null && end != null) out += "⏳ " + (if (hebrew) "תחילת הצום ${t(start)} · סיום הצום מחר ${t(end)}" else "Fast starts ${t(start)} · ends tomorrow ${t(end)}")
        }

        // Shabbat / holiday: the candle-lighting day, only on that day itself (Friday / the eve of a holiday), and when the rest day ends
        val candleDay = (0L..0L).map { date.plusDays(it) }.firstOrNull { Zmanim.isCandleLightingDay(it, inIsrael) && (it != date || time < (Zmanim.of(it, lat, lon, zone, candleMinutes)?.sunset ?: LocalTime.MAX)) }
        if (candleDay != null) {
            val z = Zmanim.of(candleDay, lat, lon, zone, candleMinutes)
            var last = candleDay.plusDays(1)
            while (dayOff(last.plusDays(1))) last = last.plusDays(1)
            val yomKippur = Holidays.on(candleDay.plusDays(1), inIsrael).any { it.id == "yom_kippur" }
            val shabbat = last.dayOfWeek == DayOfWeek.SATURDAY && Holidays.on(last, inIsrael).none { it.dayOff && it.kind == HolidayKind.MAJOR }
            val endLabel = if (yomKippur) (if (hebrew) "סיום הצום" else "Fast ends") else if (shabbat) (if (hebrew) "צאת השבת" else "Shabbat ends") else (if (hebrew) "צאת החג" else "Holiday ends")
            val portion = if (hebrew && shabbat) com.clockweather.core.hebrew.Parsha.ofShabbat(last, inIsrael)?.let { "פרשת ${com.clockweather.core.hebrew.ParshaNames.label(it)} · " } ?: "" else ""
            if (z != null) out += portion + "🕯 " + (if (yomKippur) (if (hebrew) "תחילת הצום ${t(z.candleLighting)}" else "Fast starts ${t(z.candleLighting)}") else (if (dayOff(candleDay)) (if (hebrew) "הדלקת נרות אחרי ${t(night(candleDay))}" else "Candles after ${t(night(candleDay))}") else if (hebrew) "הדלקת נרות ${t(z.candleLighting)}" else "Candles ${t(z.candleLighting)}")) +
                (night(last)?.let { " · ✨ $endLabel ${t(it)}" } ?: "")
        } else if (dayOff(date) || (Zmanim.isCandleLightingDay(date, inIsrael) && time >= (SunTimes.compute(date, lat, lon, zone)?.sunset ?: LocalTime.MAX))) {
            // already inside the rest day (or past sunset on its eve): only its end is still ahead
            var last = if (dayOff(date)) date else date.plusDays(1)
            while (dayOff(last.plusDays(1))) last = last.plusDays(1)
            val e = night(last)
            val shabbat = last.dayOfWeek == DayOfWeek.SATURDAY && Holidays.on(last, inIsrael).none { it.dayOff && it.kind == HolidayKind.MAJOR }
            if (e != null && !(last == date && time >= e)) out += "✨ " + (if (shabbat) (if (hebrew) "צאת השבת" else "Shabbat ends") else (if (hebrew) "צאת החג" else "Holiday ends")) + " ${t(e)}"
        }
        return out
    }
}
