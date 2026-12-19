package com.clockweather.core.weather

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TomorrowTextTest {
    private val zone = ZoneId.of("UTC")
    private fun day(d: String, hi: Double, lo: Double) = DayForecast(LocalDate.parse(d), hi, lo, null, null, Sky.CLEAR, null, null)
    private val f = Forecast("p", zone, 0L, null, listOf(day("2026-12-09", 20.0, 10.0), day("2026-12-10", 22.4, 15.2)), emptyList())
    private val now = Instant.parse("2026-12-09T08:00:00Z")

    @Test fun texts() {
        assertEquals("מחר 22°/15°", TomorrowText.of(f, now, false, true))
        assertEquals("Tomorrow 22°/15°", TomorrowText.of(f, now, false, false))
        assertEquals("Tmrw 72°/59°", TomorrowText.of(f, now, true, false, short = true))
    }
    @Test fun noTomorrowNoText() {
        assertNull(TomorrowText.of(f, Instant.parse("2026-12-10T08:00:00Z"), false, true))
        assertNull(TomorrowText.of(null, now, false, true))
    }
}
