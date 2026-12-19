package com.clockweather.core.weather

import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WeekChartTest {
    private val today = LocalDate.of(2026, 12, 11)
    private fun day(i: Int, max: Double, min: Double, rain: Int? = 10, mm: Double? = 0.0) =
        DayForecast(today.plusDays(i.toLong()), max, min, rain, mm, Sky.CLEAR, null, null)
    private fun fc(id: String, vararg d: DayForecast) = Forecast(id, ZoneId.of("Asia/Jerusalem"), 1_000L, null, d.toList(), emptyList())
    private fun week(vararg maxes: Double, rain: (Int) -> Int = { 10 }) = maxes.mapIndexed { i, m -> day(i, m, m - 8, rain(i), if (rain(i) >= 60) 5.0 else 0.0) }.toTypedArray()

    @Test fun marksRainHeatAndCold() {
        assertTrue(DayMark.RAIN in WeekChart.marksOf(day(0, 20.0, 12.0, rain = 70)))
        assertTrue(DayMark.RAIN in WeekChart.marksOf(day(0, 20.0, 12.0, rain = 20, mm = 3.0)))
        assertFalse(DayMark.RAIN in WeekChart.marksOf(day(0, 20.0, 12.0, rain = 40, mm = 0.5)))
        assertTrue(DayMark.HEAT in WeekChart.marksOf(day(0, 36.0, 24.0)))
        assertTrue(DayMark.EXTREME_HEAT in WeekChart.marksOf(day(0, 41.0, 26.0)))
        assertTrue(DayMark.COLD in WeekChart.marksOf(day(0, 12.0, 3.0)))
    }

    @Test fun buildsASharedAxisAndSkipsPlacesWithoutAForecast() {
        val m = WeekChart.build(listOf(Triple("a", "Tel Aviv", fc("a", *week(22.0, 23.0, 24.0, 25.0, 26.0, 27.0, 28.0))), Triple("b", "Eilat", null), Triple("c", "Haifa", fc("c", *week(15.0, 16.0, 17.0, 18.0, 19.0, 20.0, 21.0)))), today)
        assertEquals(2, m.series.size)
        assertEquals(7, m.dates.size)
        assertTrue(m.axisMinC <= 7.0 && m.axisMaxC >= 30.0)
        // a forecast that stops early leaves nulls, never invented numbers
        val short = WeekChart.build(listOf(Triple("a", "A", fc("a", day(0, 20.0, 10.0), day(1, 21.0, 11.0)))), today)
        assertEquals(listOf(20.0, 21.0, null, null, null, null, null), short.series[0].maxC)
    }

    @Test fun adviceNamesRainyDaysHeatWaveAndTheBestDay() {
        val rainy = WeekChart.build(listOf(Triple("a", "Tel Aviv", fc("a", *week(22.0, 23.0, 24.0, 25.0, 26.0, 27.0, 28.0) { if (it == 2) 80 else 10 }))), today)
        val a = WeekChart.advice(rainy, today, false, true)
        assertTrue(a.any { it.startsWith("🌧") && it.contains("יום ראשון") || it.startsWith("🌧") }, a.toString())
        assertTrue(a.any { it.startsWith("⭐") }, a.toString())
        assertFalse(a.any { it.contains("🌧") && it.contains("היום,") })

        val hot = WeekChart.build(listOf(Triple("a", "Eilat", fc("a", *week(36.0, 38.0, 39.0, 33.0, 30.0, 29.0, 28.0)))), today)
        assertTrue(WeekChart.advice(hot, today, false, false).any { it.contains("Heat wave") })
    }

    @Test fun comparisonNamesWarmestAndCoolest() {
        val m = WeekChart.build(listOf(Triple("a", "Eilat", fc("a", *week(34.0, 34.0, 34.0, 34.0, 34.0, 34.0, 34.0))), Triple("b", "Jerusalem", fc("b", *week(18.0, 18.0, 18.0, 18.0, 18.0, 18.0, 18.0)))), today)
        val a = WeekChart.advice(m, today, false, true).joinToString("\n")
        assertTrue(a.contains("הכי חם השבוע: Eilat") && a.contains("הכי קריר: Jerusalem"), a)
    }

    @Test fun staleAndLowConfidenceAreFlagged() {
        assertTrue(WeekChart.isStale(0, 100_000)); assertTrue(WeekChart.isStale(1_000, 1_000 + 7 * 3600)); assertFalse(WeekChart.isStale(1_000, 1_000 + 3600))
        assertFalse(WeekChart.lowConfidence(4)); assertTrue(WeekChart.lowConfidence(5))
        val far = WeekChart.build(listOf(Triple("a", "A", fc("a", *week(22.0, 22.0, 22.0, 22.0, 22.0, 22.0, 22.0) { if (it == 6) 90 else 10 }))), today)
        assertTrue(WeekChart.advice(far, today, false, false).any { it.startsWith("ℹ") })
        assertEquals("Today", WeekChart.dayName(today, today, false)); assertEquals("מחר", WeekChart.dayName(today.plusDays(1), today, true))
    }

    @Test fun carriesSkyWindAndUvPerDayAndKnowsHowManyDaysItHas() {
        val h = HourPoint(today.plusDays(1).atTime(14, 0), 25.0, 10, 0.0, 40, Sky.CLEAR, true, uvIndex = 8.0, windKmh = 33.0)
        val f = Forecast("a", ZoneId.of("Asia/Jerusalem"), 1_000L, null, listOf(day(0, 20.0, 10.0), day(1, 22.0, 12.0).copy(sky = Sky.RAIN)), listOf(h))
        val s = WeekChart.build(listOf(Triple("a", "A", f)), today).series[0]
        assertEquals(2, s.knownDays)
        assertEquals(Sky.RAIN, s.sky[1]); assertEquals(33.0, s.windKmh[1]); assertEquals(8.0, s.uvMax[1]); assertEquals(null, s.windKmh[0])
        assertEquals("🌧", SkyEmoji.of(Sky.RAIN)); assertEquals("", SkyEmoji.of(null))
    }

    @Test fun weatherIsFetchedForAWholeWeekByDefault() {
        assertTrue("forecast_days=7" in OpenMeteo.forecastUrl(32.0, 34.8))
    }
}
