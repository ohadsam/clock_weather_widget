package com.clockweather.core.sun

import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class GoldenHourTest {
    @Test fun windowsAroundSunriseAndSunset() {
        val l = GoldenHour.of(LocalTime.of(6, 30), LocalTime.of(17, 0))
        assertEquals(LocalTime.of(6, 0), l.morningBlue.from)
        assertEquals(LocalTime.of(7, 30), l.morningGolden.to)
        assertEquals(LocalTime.of(16, 0), l.eveningGolden.from)
        assertEquals(LocalTime.of(17, 30), l.eveningBlue.to)
    }

    @Test fun nextWindowIsTheCurrentThenTheComingOne() {
        val l = GoldenHour.of(LocalTime.of(6, 0), LocalTime.of(18, 0))
        val during = GoldenHour.next(l, LocalTime.of(6, 30))
        assertEquals(true, during.active); assertEquals(30, during.minutes)
        val noon = GoldenHour.next(l, LocalTime.of(12, 0))
        assertEquals(false, noon.active); assertEquals(300, noon.minutes); assertEquals(LocalTime.of(17, 0), noon.window.from)
        val night = GoldenHour.next(l, LocalTime.of(23, 0))
        assertEquals(true, night.tomorrow); assertEquals(7 * 60, night.minutes)
    }
}
