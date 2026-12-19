package com.clockweather.core.weather

import java.time.DayOfWeek
import java.time.LocalDate

/** What a day looks like for the week chart's markers. */
enum class DayMark { RAIN, HEAT, EXTREME_HEAT, COLD }

/** One place's week: a value per date of the shared [WeekModel.dates] (null = the forecast does not reach that day). */
data class WeekSeries(
    val placeId: String, val name: String,
    val maxC: List<Double?>, val minC: List<Double?>, val rainPct: List<Int?>, val rainMm: List<Double?>,
    val marks: List<Set<DayMark>>,
    val sky: List<Sky?> = emptyList(), val windKmh: List<Double?> = emptyList(), val uvMax: List<Double?> = emptyList(),
) {
    /** Days that actually have a forecast. */
    val knownDays: Int get() = maxC.count { it != null }
}

/** One small symbol per sky, for the chart and the table. */
object SkyEmoji {
    fun of(sky: Sky?): String = when (sky) {
        Sky.CLEAR -> "☀️"; Sky.MOSTLY_CLEAR -> "🌤"; Sky.PARTLY_CLOUDY -> "⛅"; Sky.OVERCAST -> "☁️"; Sky.FOG -> "🌫"
        Sky.DRIZZLE -> "🌦"; Sky.RAIN, Sky.HEAVY_RAIN -> "🌧"; Sky.FREEZING_RAIN, Sky.HAIL -> "🌨"; Sky.SNOW -> "❄️"; Sky.THUNDERSTORM -> "⛈"
        else -> ""
    }
}

data class WeekModel(val dates: List<LocalDate>, val series: List<WeekSeries>, val axisMinC: Double, val axisMaxC: Double) {
    val isEmpty: Boolean get() = series.isEmpty() || dates.isEmpty()
    /** Days on which at least one of the shown places has this mark. */
    fun anyMark(dayIndex: Int, mark: DayMark): Boolean = series.any { mark in it.marks.getOrNull(dayIndex).orEmpty() }
}

/**
 * The weekly weather chart of one or several places on a shared axis, with the days that matter (rain, heat wave, cold) marked, plus
 * plain-language advice built from the same numbers. Pure: forecasts and today's date are parameters.
 */
object WeekChart {
    const val DAYS = 7
    const val RAIN_PCT = 60
    const val RAIN_MM = 2.0
    const val COLD_C = 5.0
    const val PLEASANT_MIN = 18.0
    const val PLEASANT_MAX = 30.0
    const val PLEASANT_TARGET = 24.0
    /** From the 6th day on a forecast is much less certain: the chart draws those days dashed and the advice says so. */
    const val LOW_CONFIDENCE_FROM = 5
    /** A forecast older than this is flagged as possibly out of date. */
    const val STALE_AFTER_SEC = 6 * 3600L

    fun lowConfidence(dayIndex: Int) = dayIndex >= LOW_CONFIDENCE_FROM
    fun isStale(fetchedAtEpochSec: Long, nowEpochSec: Long) = fetchedAtEpochSec <= 0 || nowEpochSec - fetchedAtEpochSec > STALE_AFTER_SEC

    fun marksOf(d: DayForecast): Set<DayMark> = buildSet {
        if ((d.rainChancePct ?: 0) >= RAIN_PCT || (d.rainSumMm ?: 0.0) >= RAIN_MM) add(DayMark.RAIN)
        if (d.maxC >= WeatherWarnings.EXTREME_HEAT_C) add(DayMark.EXTREME_HEAT) else if (d.maxC >= WeatherWarnings.HEAT_C) add(DayMark.HEAT)
        if (d.minC <= COLD_C) add(DayMark.COLD)
    }

    /** [places] = (id, name, forecast); places without a forecast are simply left out. The week starts at [today] (in each forecast's own zone the dates are plain calendar dates). */
    fun build(places: List<Triple<String, String, Forecast?>>, today: LocalDate): WeekModel {
        val dates = (0 until DAYS).map { today.plusDays(it.toLong()) }
        val series = places.mapNotNull { (id, name, f) ->
            f ?: return@mapNotNull null
            val byDate = f.days.associateBy { it.date }
            if (dates.none { it in byDate }) return@mapNotNull null
            val days = dates.map { byDate[it] }
            val hours = dates.map { f.hoursOf(it) }
            WeekSeries(id, name, days.map { it?.maxC }, days.map { it?.minC }, days.map { it?.rainChancePct }, days.map { it?.rainSumMm }, days.map { it?.let(::marksOf).orEmpty() },
                days.map { it?.sky }, hours.map { h -> h.mapNotNull { it.windKmh }.maxOrNull() }, hours.map { h -> h.mapNotNull { it.uvIndex }.maxOrNull() })
        }
        val all = series.flatMap { it.maxC + it.minC }.filterNotNull()
        val lo = (all.minOrNull() ?: 10.0); val hi = (all.maxOrNull() ?: 30.0)
        // a little headroom so lines never touch the frame, and never a flat axis
        val min = Math.floor(lo - 2); val max = Math.ceil(maxOf(hi + 2, min + 8))
        return WeekModel(dates, series, min, max)
    }

    private val HE_DAYS = mapOf(DayOfWeek.SUNDAY to "ראשון", DayOfWeek.MONDAY to "שני", DayOfWeek.TUESDAY to "שלישי", DayOfWeek.WEDNESDAY to "רביעי", DayOfWeek.THURSDAY to "חמישי", DayOfWeek.FRIDAY to "שישי", DayOfWeek.SATURDAY to "שבת")
    private val EN_DAYS = mapOf(DayOfWeek.SUNDAY to "Sun", DayOfWeek.MONDAY to "Mon", DayOfWeek.TUESDAY to "Tue", DayOfWeek.WEDNESDAY to "Wed", DayOfWeek.THURSDAY to "Thu", DayOfWeek.FRIDAY to "Fri", DayOfWeek.SATURDAY to "Sat")

    fun dayName(d: LocalDate, today: LocalDate, hebrew: Boolean): String = when {
        d == today -> if (hebrew) "היום" else "Today"
        d == today.plusDays(1) -> if (hebrew) "מחר" else "Tomorrow"
        else -> (if (hebrew) "יום " + HE_DAYS.getValue(d.dayOfWeek) else EN_DAYS.getValue(d.dayOfWeek))
    }

    fun shortDay(d: LocalDate, hebrew: Boolean): String = if (hebrew) HE_DAYS.getValue(d.dayOfWeek).let { if (d.dayOfWeek == DayOfWeek.SATURDAY) "שבת" else "'" + hebrewLetter(d.dayOfWeek) } else EN_DAYS.getValue(d.dayOfWeek)
    private fun hebrewLetter(d: DayOfWeek) = when (d) { DayOfWeek.SUNDAY -> "א"; DayOfWeek.MONDAY -> "ב"; DayOfWeek.TUESDAY -> "ג"; DayOfWeek.WEDNESDAY -> "ד"; DayOfWeek.THURSDAY -> "ה"; DayOfWeek.FRIDAY -> "ו"; DayOfWeek.SATURDAY -> "ש" }

    private fun join(items: List<String>, hebrew: Boolean): String =
        if (items.size <= 1) items.firstOrNull().orEmpty() else items.dropLast(1).joinToString(", ") + (if (hebrew) " ו" else " and ") + items.last()

    /** A few short sentences: rainy days, heat waves, the best day out, and (with several places) how they compare. */
    fun advice(model: WeekModel, today: LocalDate, fahrenheit: Boolean, hebrew: Boolean): List<String> {
        if (model.isEmpty) return emptyList()
        val out = ArrayList<String>()
        val multi = model.series.size > 1
        fun at(s: WeekSeries) = if (multi) (if (hebrew) " ב${s.name}" else " in ${s.name}") else ""
        for (s in model.series) {
            val rainy = model.dates.indices.filter { DayMark.RAIN in s.marks[it] }
            if (rainy.isNotEmpty()) out += (if (hebrew) "🌧 גשם צפוי${at(s)}: " else "🌧 Rain expected${at(s)}: ") + join(rainy.map { dayName(model.dates[it], today, hebrew) }, hebrew)
            val hot = model.dates.indices.filter { s.marks[it].any { m -> m == DayMark.HEAT || m == DayMark.EXTREME_HEAT } }
            if (hot.isNotEmpty()) {
                val peak = hot.maxByOrNull { s.maxC[it] ?: 0.0 }!!
                val wave = hot.size >= 3 && hot.zipWithNext().count { (a, b) -> b == a + 1 } >= 2
                val t = TempFormat.short(s.maxC[peak] ?: 0.0, fahrenheit)
                out += (if (hebrew) (if (wave) "🔥 גל חום${at(s)}" else "🔥 חם מאוד${at(s)}") else (if (wave) "🔥 Heat wave${at(s)}" else "🔥 Very hot${at(s)}")) +
                    (if (hebrew) ": ${join(hot.map { dayName(model.dates[it], today, true) }, true)}, השיא $t ${dayName(model.dates[peak], today, true)}" else ": ${join(hot.map { dayName(model.dates[it], today, false) }, false)}, peak $t ${dayName(model.dates[peak], today, false)}")
            }
            val cold = model.dates.indices.filter { DayMark.COLD in s.marks[it] }
            if (cold.isNotEmpty()) out += (if (hebrew) "🥶 קר${at(s)}: " else "🥶 Cold${at(s)}: ") + join(cold.map { dayName(model.dates[it], today, hebrew) }, hebrew)
        }
        // best day out: dry, pleasant, closest to 24 degrees; across all shown places
        data class Pick(val s: WeekSeries, val i: Int, val score: Double)
        val picks = model.series.flatMap { s -> model.dates.indices.mapNotNull { i ->
            val mx = s.maxC[i] ?: return@mapNotNull null
            if (DayMark.RAIN in s.marks[i] || mx !in PLEASANT_MIN..PLEASANT_MAX) null else Pick(s, i, Math.abs(mx - PLEASANT_TARGET) + (s.rainPct[i] ?: 0) / 25.0)
        } }
        picks.minByOrNull { it.score }?.let { b ->
            out += "⭐ " + (if (hebrew) "היום הטוב ליציאה: ${dayName(model.dates[b.i], today, true)}${at(b.s)} (${TempFormat.short(b.s.maxC[b.i] ?: 0.0, fahrenheit)}, ללא גשם)" else "Best day out: ${dayName(model.dates[b.i], today, false)}${at(b.s)} (${TempFormat.short(b.s.maxC[b.i] ?: 0.0, fahrenheit)}, dry)")
        }
        if (multi) {
            fun avgMax(s: WeekSeries) = s.maxC.filterNotNull().average()
            val withData = model.series.filter { s -> s.maxC.any { it != null } }
            if (withData.size > 1) {
                val warm = withData.maxByOrNull { avgMax(it) }!!; val cool = withData.minByOrNull { avgMax(it) }!!
                out += "↔ " + (if (hebrew) "הכי חם השבוע: ${warm.name} (ממוצע ${TempFormat.short(avgMax(warm), fahrenheit)}), הכי קריר: ${cool.name} (${TempFormat.short(avgMax(cool), fahrenheit)})"
                else "Warmest this week: ${warm.name} (avg ${TempFormat.short(avgMax(warm), fahrenheit)}), coolest: ${cool.name} (${TempFormat.short(avgMax(cool), fahrenheit)})")
                val wet = withData.maxByOrNull { s -> s.marks.count { DayMark.RAIN in it } }!!
                val wetDays = wet.marks.count { DayMark.RAIN in it }
                if (wetDays > 0) out += "☔ " + (if (hebrew) "הכי הרבה גשם: ${wet.name} ($wetDays ימים)" else "Most rain: ${wet.name} ($wetDays days)")
            }
        }
        // honesty about certainty: later days are less reliable, and "rain" is a chance, not a promise
        val farMarked = model.series.any { s -> (LOW_CONFIDENCE_FROM until DAYS).any { s.marks.getOrNull(it)?.isNotEmpty() == true } }
        if (farMarked) out += if (hebrew) "ℹ ימים רחוקים (מהיום ה‑6) פחות מדויקים — כדאי לבדוק שוב קרוב יותר" else "ℹ Days 6 and 7 are much less certain — check again closer to the day"
        if (out.isEmpty()) out += if (hebrew) "☀ שבוע שקט: אין גשם, חום או קור חריגים" else "☀ A calm week: no rain, heat or cold to worry about"
        return out
    }
}
