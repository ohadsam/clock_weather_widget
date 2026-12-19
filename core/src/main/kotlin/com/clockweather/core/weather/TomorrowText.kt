package com.clockweather.core.weather

/** The small "tomorrow" line of the weather panel, e.g. `מחר 22°/15°` or `Tomorrow 72°/59°`. Null when the forecast has no tomorrow. */
object TomorrowText {
    fun of(forecast: Forecast?, now: java.time.Instant, fahrenheit: Boolean, hebrew: Boolean, short: Boolean = false): String? {
        forecast ?: return null
        val today = now.atZone(forecast.zone).toLocalDate()
        val d = forecast.days.firstOrNull { it.date == today.plusDays(1) } ?: return null
        val label = if (hebrew) "מחר" else if (short) "Tmrw" else "Tomorrow"
        return "$label ${TempFormat.short(d.maxC, fahrenheit)}/${TempFormat.short(d.minC, fahrenheit)}"
    }
}
