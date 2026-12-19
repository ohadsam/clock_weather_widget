package com.clockweather.core.sun

import com.clockweather.core.hebrew.HolidayKind
import com.clockweather.core.hebrew.Holidays
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Jewish times of day computed offline: nightfall (tzeit hakochavim, sun 8.5 degrees below the horizon) and the Shabbat/holiday
 * candle lighting (a set number of minutes before sunset) and havdalah (= nightfall). Pure: date and place are parameters.
 */
object Zmanim {
    const val NIGHTFALL_DEGREES = 8.5
    /** Israeli cities light 20 minutes before sunset. */
    const val DEFAULT_CANDLE_MINUTES = 20
    /** The custom outside Israel. */
    const val DIASPORA_CANDLE_MINUTES = 18
    /** Jerusalem's custom: candles 40 minutes before sunset. */
    const val JERUSALEM_CANDLE_MINUTES = 40
    /** "Decide from the place": 40 within about 15 km of Jerusalem's centre, [DEFAULT_CANDLE_MINUTES] elsewhere in Israel, else [DIASPORA_CANDLE_MINUTES]. */
    const val AUTO = -1

    fun candleMinutesFor(lat: Double, lon: Double): Int {
        val dLat = Math.toRadians(lat - 31.7683); val dLon = Math.toRadians(lon - 35.2137)
        val a = Math.sin(dLat / 2).let { it * it } + Math.cos(Math.toRadians(31.7683)) * Math.cos(Math.toRadians(lat)) * Math.sin(dLon / 2).let { it * it }
        val km = 2 * 6371.0 * Math.asin(Math.sqrt(a))
        val inIsrael = lat in 29.4..33.4 && lon in 34.2..35.95
        return if (km <= 15.0) JERUSALEM_CANDLE_MINUTES else if (inIsrael) DEFAULT_CANDLE_MINUTES else DIASPORA_CANDLE_MINUTES
    }

    data class Day(val sunset: LocalTime, val nightfall: LocalTime?, val candleLighting: LocalTime)

    fun of(date: LocalDate, lat: Double, lon: Double, zone: ZoneId, candleMinutes: Int = AUTO): Day? {
        val minutes = if (candleMinutes < 0) candleMinutesFor(lat, lon) else candleMinutes
        val sun = SunTimes.compute(date, lat, lon, zone) ?: return null
        val night = SunTimes.eveningAtDepression(date, lat, lon, zone, NIGHTFALL_DEGREES)
        return Day(sun.sunset, night, sun.sunset.minusMinutes(minutes.toLong()))
    }

    /** Friday or the eve of a Yom Tov: candle lighting applies that evening. */
    fun isCandleLightingDay(date: LocalDate, inIsrael: Boolean = true): Boolean =
        date.dayOfWeek == DayOfWeek.FRIDAY || Holidays.on(date.plusDays(1), inIsrael).any { it.kind == HolidayKind.MAJOR && it.dayOff }
}
