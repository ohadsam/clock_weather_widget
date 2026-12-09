package com.clockweather.core.sun

import java.time.LocalTime

/**
 * Photographers' light, as a simple rule around sunrise and sunset (an approximation: golden hour is the hour next to the sun's rise/set,
 * blue hour the half hour just before sunrise / after sunset). The card says "about".
 */
object GoldenHour {
    data class Window(val from: LocalTime, val to: LocalTime)
    data class Light(val morningBlue: Window, val morningGolden: Window, val eveningGolden: Window, val eveningBlue: Window)

    fun of(sunrise: LocalTime, sunset: LocalTime): Light = Light(
        morningBlue = Window(sunrise.minusMinutes(30), sunrise),
        morningGolden = Window(sunrise, sunrise.plusMinutes(60)),
        eveningGolden = Window(sunset.minusMinutes(60), sunset),
        eveningBlue = Window(sunset, sunset.plusMinutes(30)),
    )
}
