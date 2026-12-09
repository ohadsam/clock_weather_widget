package com.clockweather.core.weather

/**
 * Plain-language warnings for a day: heat, strong wind, high UV. Thresholds are deliberately conservative so a warning means something.
 * Pure: the forecast day and that day's hours are parameters.
 */
object WeatherWarnings {
    const val HEAT_C = 35.0
    const val EXTREME_HEAT_C = 40.0
    const val WIND_KMH = 50.0
    const val UV = 8.0

    enum class Kind { HEAT, WIND, UV }
    data class Warning(val kind: Kind, val text: String)

    fun of(day: DayForecast?, hours: List<HourPoint>, fahrenheit: Boolean, hebrew: Boolean): List<Warning> {
        day ?: return emptyList()
        val out = ArrayList<Warning>()
        if (day.maxC >= HEAT_C) {
            val t = TempFormat.short(day.maxC, fahrenheit)
            out += Warning(Kind.HEAT, if (day.maxC >= EXTREME_HEAT_C) (if (hebrew) "חום קיצוני עד $t" else "Extreme heat up to $t") else (if (hebrew) "חם מאוד: עד $t" else "Very hot: up to $t"))
        }
        val wind = hours.mapNotNull { it.windKmh }.maxOrNull()
        if (wind != null && wind >= WIND_KMH) out += Warning(Kind.WIND, if (hebrew) "רוח חזקה: עד ${wind.toInt()} קמ״ש" else "Strong wind: up to ${wind.toInt()} km/h")
        val uv = hours.mapNotNull { it.uvIndex }.maxOrNull()
        if (uv != null && uv >= UV) out += Warning(Kind.UV, if (hebrew) "קרינת UV גבוהה: ${uv.toInt()}" else "High UV: ${uv.toInt()}")
        return out
    }
}
