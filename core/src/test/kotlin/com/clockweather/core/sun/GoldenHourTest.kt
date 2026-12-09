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
}
