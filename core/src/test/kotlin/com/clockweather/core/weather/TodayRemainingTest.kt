package com.clockweather.core.weather

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

class TodayRemainingTest {
    private val zone = ZoneId.of("UTC")
    private val date = LocalDate.of(2026, 12, 10)
    private fun hour(h: Int, rain: Int, sky: Sky) = HourPoint(LocalDateTime.of(date, java.time.LocalTime.of(h, 0)), 15.0, rain, null, null, sky, true)
    private val day = DayForecast(date, 18.0, 9.0, 80, 4.0, Sky.RAIN, null, null)
    private val f = Forecast("p", zone, 0, null, listOf(day), listOf(hour(1, 80, Sky.RAIN), hour(2, 80, Sky.RAIN), hour(14, 5, Sky.CLEAR), hour(20, 10, Sky.CLEAR)))

    @Test fun aShowerThatAlreadyPassedIsNotReported() {
        val now = Instant.parse("2026-12-10T13:30:00Z")
        val left = f.todayRemaining(now)!!
        assertEquals(10, left.rainChancePct)
        assertEquals(Sky.CLEAR, left.sky)
        assertEquals(Outlook.SUNNY, WeatherOutlook.of(left))
    }

    @Test fun earlyInTheDayTheWholeDayStillCounts() {
        assertEquals(80, f.todayRemaining(Instant.parse("2026-12-10T00:10:00Z"))!!.rainChancePct)
    }

    @Test fun noHoursLeftFallsBackToTheDay() {
        assertEquals(80, f.todayRemaining(Instant.parse("2026-12-10T23:30:00Z"))!!.rainChancePct)
    }
}
