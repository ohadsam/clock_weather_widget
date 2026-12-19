package com.clockweather.core.sun

import java.time.LocalTime

/**
 * Photographers' light, as a simple rule around sunrise and sunset (an approximation: golden hour is the hour next to the sun's rise/set,
 * blue hour the half hour just before sunrise / after sunset). The card says "about".
 */
object GoldenHour {
    data class Window(val from: LocalTime, val to: LocalTime)
    data class Light(val morningBlue: Window, val morningGolden: Window, val eveningGolden: Window, val eveningBlue: Window)

    /** The golden window to talk about: the one now, else the next one today, else tomorrow's morning one ([tomorrow] = true). */
    data class Next(val window: Window, val active: Boolean, val tomorrow: Boolean, val minutes: Int)

    fun next(light: Light, now: LocalTime): Next {
        for (w in listOf(light.morningGolden, light.eveningGolden)) {
            if (now >= w.from && now < w.to) return Next(w, true, false, java.time.Duration.between(now, w.to).toMinutes().toInt())
            if (now < w.from) return Next(w, false, false, java.time.Duration.between(now, w.from).toMinutes().toInt())
        }
        val w = light.morningGolden
        return Next(w, false, true, java.time.Duration.between(now, LocalTime.MAX).toMinutes().toInt() + 1 + w.from.hour * 60 + w.from.minute)
    }

    fun of(sunrise: LocalTime, sunset: LocalTime): Light = Light(
        morningBlue = Window(sunrise.minusMinutes(30), sunrise),
        morningGolden = Window(sunrise, sunrise.plusMinutes(60)),
        eveningGolden = Window(sunset.minusMinutes(60), sunset),
        eveningBlue = Window(sunset, sunset.plusMinutes(30)),
    )
}
