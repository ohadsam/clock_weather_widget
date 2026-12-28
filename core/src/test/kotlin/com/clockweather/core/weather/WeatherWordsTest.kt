package com.clockweather.core.weather

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WeatherWordsTest {
    private fun p(mm: Double?, sky: Sky = Sky.RAIN, he: Boolean = true) = WeatherWords.precipitation(mm, sky, he)

    @Test fun rainScaleFromDrizzleToTorrential() {
        assertNull(p(0.0, Sky.CLEAR)); assertNull(p(null, Sky.OVERCAST))
        assertEquals("טפטוף", p(0.3)!!.text); assertEquals("גשם קל", p(1.0)!!.text); assertEquals("גשם בינוני", p(4.0)!!.text)
        assertEquals("גשם חזק", p(10.0)!!.text); assertEquals("גשם עז מאוד", p(25.0)!!.text)
        assertEquals("Light rain", p(1.0, he = false)!!.text)
        assertEquals(WeatherWords.Level.SEVERE, p(25.0)!!.level)
    }

    @Test fun snowAndSpecialSkies() {
        assertEquals("שלג קל", p(0.2, Sky.SNOW)!!.text); assertEquals("שלג", p(1.0, Sky.SNOW)!!.text); assertEquals("שלג כבד", p(3.0, Sky.SNOW)!!.text)
        assertEquals("סופת רעמים", p(1.0, Sky.THUNDERSTORM)!!.text); assertEquals("ברד", p(1.0, Sky.HAIL)!!.text); assertEquals("גשם קפוא", p(0.5, Sky.FREEZING_RAIN)!!.text)
    }

    @Test fun windSteps() {
        val t = { v: Double -> WeatherWords.wind(v, true)!!.text }
        assertEquals("שקט", t(3.0)); assertEquals("רוח קלה", t(12.0)); assertEquals("רוח בינונית", t(25.0)); assertEquals("רוח חזקה", t(40.0))
        assertEquals("רוח חזקה מאוד", t(60.0)); assertEquals("סערה", t(80.0)); assertEquals("סופה", t(110.0))
        assertEquals("Strong wind 40 km/h", WeatherWords.windText(40.0, false))
        assertEquals("רוח קלה 14 קמ״ש", WeatherWords.windText(14.0, true)); assertNull(WeatherWords.wind(null, true))
    }

    @Test fun heatWordsIncludeSharavAndHumidHeat() {
        fun h(t: Double, hum: Int?, sky: Sky = Sky.CLEAR) = WeatherWords.heat(t, null, hum, sky, true)!!.text
        assertEquals("שרב", h(36.0, 20)); assertEquals("חם מאוד ולח", h(36.0, 70)); assertEquals("חום כבד", h(39.0, 30)); assertEquals("חום קיצוני", h(43.0, 20))
        assertEquals("חם ולח", h(33.0, 70)); assertEquals("חם מאוד", h(33.0, 40)); assertEquals("חם", h(29.0, 40)); assertEquals("אביך ולח", h(26.0, 80))
        assertEquals("חמים", h(26.0, 50)); assertEquals("נעים", h(22.0, 50)); assertEquals("קריר", h(15.0, 50)); assertEquals("קר", h(8.0, 50)); assertEquals("כפור", h(-2.0, 50))
        assertEquals("חום כבד", WeatherWords.heat(30.0, 39.0, 50, Sky.CLEAR, true)!!.text) // "feels like" wins
    }

    private fun hour(h: Int, mm: Double?, sky: Sky, chance: Int? = 50, wind: Double? = 10.0) =
        HourPoint(LocalDateTime.of(2026, 12, 28, h, 0), 15.0, chance, mm, 60, sky, true, null, wind, 14.0)

    @Test fun hourWordsCombineAmountAndStrength() {
        val w = WeatherWords.ofHour(hour(10, 1.2, Sky.RAIN, wind = 35.0), true)
        assertEquals("גשם קל · 1.2 מ״מ", w.precipitation); assertEquals("רוח חזקה 35 קמ״ש", w.wind); assertEquals("קריר", w.heat)
        assertNull(WeatherWords.ofHour(hour(10, 0.0, Sky.CLEAR, 5), true).precipitation)
    }

    @Test fun dayPrecipitationNamesTheStrongestHour() {
        val day = DayForecast(LocalDate.of(2026, 12, 28), 18.0, 10.0, 70, 5.0, Sky.RAIN, null, null)
        val hours = listOf(hour(8, 0.0, Sky.CLEAR), hour(9, 0.4, Sky.DRIZZLE), hour(10, 3.0, Sky.RAIN), hour(11, 1.0, Sky.RAIN))
        val d = assertNotNull(WeatherWords.ofDayPrecipitation(day, hours, true))
        assertEquals("גשם בינוני · 4.4 מ״מ · 70%", d.text); assertTrue(d.detail.contains("10:00"), d.detail)
        assertNull(WeatherWords.ofDayPrecipitation(day.copy(rainSumMm = 0.0, rainChancePct = 0), listOf(hour(8, 0.0, Sky.CLEAR)), true))
    }

    @Test fun widgetLinesSayRainThenHeatAndWind() {
        val zone = ZoneId.of("Asia/Jerusalem")
        val day = DayForecast(LocalDate.of(2026, 12, 28), 18.0, 10.0, 70, 5.0, Sky.RAIN, null, null)
        val f = Forecast("p", zone, 0, CurrentWeather(15.0, 13.0, 70, 22.0, Sky.RAIN, true), listOf(day), listOf(hour(10, 1.0, Sky.RAIN), hour(11, 2.0, Sky.RAIN)))
        val l = WeatherWords.widgetLines(f, LocalDateTime.of(2026, 12, 28, 10, 5).atZone(zone).toInstant(), false, true)
        assertTrue(l.first!!.startsWith("גשם") && l.first!!.contains("מ״מ"), l.first)
        assertTrue(l.second!!.contains("קריר") && l.second!!.contains("💨 רוח בינונית 22 קמ״ש"), l.second)
    }
}
