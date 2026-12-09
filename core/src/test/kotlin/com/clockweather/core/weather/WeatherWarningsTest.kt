package com.clockweather.core.weather

import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WeatherWarningsTest {
    private fun day(max: Double) = DayForecast(LocalDate.of(2026, 7, 1), max, 22.0, null, null, Sky.CLEAR, null, null)
    private fun hour(wind: Double?, uv: Double?) = HourPoint(LocalDateTime.of(2026, 7, 1, 12, 0), 30.0, null, null, null, Sky.CLEAR, true, uv, wind)

    @Test fun calmDayHasNoWarnings() { assertTrue(WeatherWarnings.of(day(28.0), listOf(hour(20.0, 5.0)), false, true).isEmpty()) }
    @Test fun heatWindAndUv() {
        val w = WeatherWarnings.of(day(41.0), listOf(hour(60.0, 9.0)), false, false)
        assertEquals(listOf(WeatherWarnings.Kind.HEAT, WeatherWarnings.Kind.WIND, WeatherWarnings.Kind.UV), w.map { it.kind })
        assertTrue(w[0].text.startsWith("Extreme heat"))
    }
    @Test fun nullDayNoWarnings() { assertTrue(WeatherWarnings.of(null, emptyList(), false, true).isEmpty()) }
}
