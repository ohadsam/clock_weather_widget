package com.clockweather.core.weather

import java.time.Instant

/**
 * Plain words for the numbers: how hard it rains or snows, how strong the wind is, how hot or cold it feels. One place, so the widget, the weather screen
 * and every hourly row say the same thing. Scales follow the usual meteorological ones (precipitation per hour as in the WMO / IMS wording, wind by the
 * Beaufort steps in km/h). Pure: numbers and flags in, text out.
 */
object WeatherWords {
    /** How much attention it deserves; the UI colours by it. */
    enum class Level { CALM, NOTICE, STRONG, SEVERE }

    data class Word(val text: String, val level: Level)

    fun mm(v: Double, hebrew: Boolean): String {
        val r = if (v < 10) Math.round(v * 10) / 10.0 else Math.round(v).toDouble()
        val n = if (r % 1.0 == 0.0) r.toInt().toString() else r.toString()
        return n + (if (hebrew) " מ״מ" else " mm")
    }

    private fun kmh(v: Double, hebrew: Boolean) = "${Math.round(v)} " + (if (hebrew) "קמ״ש" else "km/h")

    /** Rain / snow strength of one hour (mm of water per hour). Null when nothing falls. */
    fun precipitation(mmPerHour: Double?, sky: Sky, hebrew: Boolean): Word? {
        val v = mmPerHour ?: 0.0
        return when {
            sky == Sky.THUNDERSTORM -> Word(if (hebrew) "סופת רעמים" else "Thunderstorm", Level.SEVERE)
            sky == Sky.HAIL -> Word(if (hebrew) "ברד" else "Hail", Level.SEVERE)
            sky == Sky.FREEZING_RAIN -> Word(if (hebrew) "גשם קפוא" else "Freezing rain", Level.STRONG)
            sky == Sky.SNOW -> when {
                v < 0.5 -> Word(if (hebrew) "שלג קל" else "Light snow", Level.NOTICE)
                v < 2.0 -> Word(if (hebrew) "שלג" else "Snow", Level.STRONG)
                else -> Word(if (hebrew) "שלג כבד" else "Heavy snow", Level.SEVERE)
            }
            v < 0.1 -> if (sky.isWet) Word(sky.label(hebrew), Level.NOTICE) else null
            v < 0.5 -> Word(if (hebrew) "טפטוף" else "Drizzle", Level.NOTICE)
            v < 2.5 -> Word(if (hebrew) "גשם קל" else "Light rain", Level.NOTICE)
            v < 7.5 -> Word(if (hebrew) "גשם בינוני" else "Moderate rain", Level.STRONG)
            v < 20.0 -> Word(if (hebrew) "גשם חזק" else "Heavy rain", Level.STRONG)
            else -> Word(if (hebrew) "גשם עז מאוד" else "Torrential rain", Level.SEVERE)
        }
    }

    /** How much falls in total over a stretch (mm), in words. */
    fun amount(totalMm: Double?, hebrew: Boolean): Word? {
        val v = totalMm ?: return null
        return when {
            v < 0.2 -> null
            v < 2.0 -> Word(if (hebrew) "כמות קטנה" else "Small amount", Level.NOTICE)
            v < 10.0 -> Word(if (hebrew) "כמות בינונית" else "Moderate amount", Level.NOTICE)
            v < 25.0 -> Word(if (hebrew) "כמות גדולה" else "Large amount", Level.STRONG)
            else -> Word(if (hebrew) "כמות חריגה" else "Exceptional amount", Level.SEVERE)
        }
    }

    /** Wind speed (km/h) in words. */
    fun wind(kmh: Double?, hebrew: Boolean): Word? {
        val v = kmh ?: return null
        return when {
            v < 6 -> Word(if (hebrew) "שקט" else "Calm", Level.CALM)
            v < 20 -> Word(if (hebrew) "רוח קלה" else "Light wind", Level.CALM)
            v < 30 -> Word(if (hebrew) "רוח בינונית" else "Moderate wind", Level.NOTICE)
            v < 50 -> Word(if (hebrew) "רוח חזקה" else "Strong wind", Level.STRONG)
            v < 75 -> Word(if (hebrew) "רוח חזקה מאוד" else "Very strong wind", Level.STRONG)
            v < 100 -> Word(if (hebrew) "סערה" else "Gale", Level.SEVERE)
            else -> Word(if (hebrew) "סופה" else "Storm", Level.SEVERE)
        }
    }

    fun windText(kmh: Double?, hebrew: Boolean): String? = wind(kmh, hebrew)?.let { it.text + (if (it.level == Level.CALM && kmh!! < 6) "" else " " + kmh(kmh!!, hebrew)) }

    /**
     * How the temperature feels, in words. Uses the "feels like" value when known. Hot and dry is "sharav" (שרב), hot and humid is "hot and humid",
     * a warm humid day under a mostly clear sky is "hazy and humid" (a guess from humidity: the forecast has no visibility).
     */
    fun heat(tempC: Double?, feelsC: Double?, humidityPct: Int?, sky: Sky, hebrew: Boolean): Word? {
        val f = feelsC ?: tempC ?: return null
        val h = humidityPct
        val clearish = sky == Sky.CLEAR || sky == Sky.MOSTLY_CLEAR || sky == Sky.PARTLY_CLOUDY || sky == Sky.UNKNOWN
        fun w(he: String, en: String, l: Level) = Word(if (hebrew) he else en, l)
        return when {
            f >= 42 -> w("חום קיצוני", "Extreme heat", Level.SEVERE)
            f >= 38 -> w("חום כבד", "Severe heat", Level.SEVERE)
            f >= 35 -> if (h != null && h <= 35) w("שרב", "Dry scorching heat (sharav)", Level.STRONG) else w("חם מאוד ולח", "Very hot and humid", Level.STRONG)
            f >= 32 -> if (h != null && h >= 65) w("חם ולח", "Hot and humid", Level.STRONG) else w("חם מאוד", "Very hot", Level.STRONG)
            f >= 28 -> if (h != null && h >= 70) w("חם ולח", "Hot and humid", Level.NOTICE) else w("חם", "Hot", Level.NOTICE)
            f >= 24 -> if (h != null && h >= 75 && clearish) w("אביך ולח", "Hazy and humid", Level.NOTICE) else w("חמים", "Warm", Level.CALM)
            f >= 19 -> w("נעים", "Pleasant", Level.CALM)
            f >= 13 -> w("קריר", "Cool", Level.CALM)
            f >= 5 -> w("קר", "Cold", Level.NOTICE)
            f > 0 -> w("קר מאוד", "Very cold", Level.STRONG)
            else -> w("כפור", "Freezing", Level.STRONG)
        }
    }

    /** The three words of one hour, ready to show under the hour row. */
    data class HourWords(val precipitation: String?, val precipLevel: Level, val wind: String?, val windLevel: Level, val heat: String?, val heatLevel: Level)

    fun ofHour(h: HourPoint, hebrew: Boolean): HourWords {
        val p = precipitation(h.rainMm, h.sky, hebrew)
        // a chance without measurable rain is shown as a chance only (the percentage is on the row already)
        val pText = p?.let { it.text + (h.rainMm?.takeIf { v -> v >= 0.1 }?.let { v -> " · " + mm(v, hebrew) } ?: "") }
        val w = wind(h.windKmh, hebrew)
        val ht = heat(h.tempC, h.feelsC, h.humidityPct, h.sky, hebrew)
        return HourWords(pText, p?.level ?: Level.CALM, windText(h.windKmh, hebrew), w?.level ?: Level.CALM, ht?.text, ht?.level ?: Level.CALM)
    }

    /** What the day's rain / snow will be like: strongest hour, total and chance, e.g. "Light rain · 3.4 mm · 60%". Null when nothing is expected. */
    data class DayPrecip(val text: String, val level: Level, val detail: String)

    fun ofDayPrecipitation(day: DayForecast, hours: List<HourPoint>, hebrew: Boolean): DayPrecip? {
        val wet = hours.filter { (it.rainMm ?: 0.0) >= 0.1 || it.sky.isWet }
        val total = hours.mapNotNull { it.rainMm }.sum().takeIf { hours.any { h -> h.rainMm != null } } ?: day.rainSumMm
        val chance = day.rainChancePct
        if (wet.isEmpty() && (total ?: 0.0) < 0.1) return null
        val peak = wet.maxByOrNull { (it.rainMm ?: 0.0) + (if (it.sky.isWet) 0.01 else 0.0) }
        val word = peak?.let { precipitation(it.rainMm, it.sky, hebrew) } ?: precipitation(total, day.sky, hebrew) ?: return null
        val parts = ArrayList<String>()
        parts += word.text
        total?.takeIf { it >= 0.1 }?.let { parts += mm(it, hebrew) }
        chance?.let { parts += "$it%" }
        val peakDetail = peak?.takeIf { (it.rainMm ?: 0.0) >= 0.1 }?.let { (if (hebrew) "שיא ב-" else "peak at ") + "%02d:00".format(it.time.hour) + " (" + mm(it.rainMm!!, hebrew) + (if (hebrew) " לשעה" else "/h") + ")" } ?: ""
        return DayPrecip(parts.joinToString(" · "), word.level, peakDetail)
    }

    /** The two lines the home-screen widget shows under the temperature: first rain / snow (or the outlook), then heat and wind. */
    data class WidgetLines(val first: String?, val second: String?)

    fun widgetLines(f: Forecast, now: Instant, fahrenheit: Boolean, hebrew: Boolean): WidgetLines {
        val day = f.today(now) ?: return WidgetLines(null, null)
        val from = now.atZone(f.zone).toLocalDateTime().truncatedTo(java.time.temporal.ChronoUnit.HOURS)
        val remaining = f.hours.filter { it.time.toLocalDate() == day.date && !it.time.isBefore(from) }
        val rem = ofDayPrecipitation(day.copy(rainChancePct = remaining.mapNotNull { it.rainChancePct }.maxOrNull() ?: day.rainChancePct), remaining, hebrew)
        val cur = f.current
        val hourNow = remaining.firstOrNull()
        val heat = heat(cur?.tempC ?: hourNow?.tempC, cur?.feelsLikeC ?: hourNow?.feelsC, cur?.humidityPct ?: hourNow?.humidityPct, cur?.sky ?: day.sky, hebrew)
        val windNow = windText(cur?.windKmh ?: hourNow?.windKmh, hebrew)
        val feels = (cur?.feelsLikeC ?: hourNow?.feelsC)?.let { (if (hebrew) "מרגיש " else "feels ") + TempFormat.short(it, fahrenheit) }
        val second = listOfNotNull(heat?.text?.let { h -> if (feels != null) "$h ($feels)" else h }, windNow?.let { "💨 $it" }).joinToString(" · ").ifEmpty { null }
        return WidgetLines(rem?.text, second)
    }
}
