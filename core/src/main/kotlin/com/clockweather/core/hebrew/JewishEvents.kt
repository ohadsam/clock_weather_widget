package com.clockweather.core.hebrew

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** One upcoming (or current) Jewish special day: [daysUntil] 0 = today. */
data class JewishEvent(val date: LocalDate, val holiday: Holiday, val daysUntil: Int)

/**
 * "What is coming": Rosh Chodesh, fasts, holidays, Hanukkah, Purim, modern days... in date order, built from [Holidays.on]. A multi-day holiday
 * (Chol HaMoed, Hanukkah, the two Rosh Chodesh days) is listed once, at its first day. Shabbat itself is not an event. Pure: no clock.
 */
object JewishEvents {
    /** Events from [from] (inclusive) over the next [horizonDays] days, at most [max], optionally only some [kinds]. */
    fun upcoming(from: LocalDate, inIsrael: Boolean, horizonDays: Int = 45, max: Int = 8, kinds: Set<HolidayKind>? = null): List<JewishEvent> {
        val out = ArrayList<JewishEvent>()
        var previousIds = Holidays.on(from.minusDays(1), inIsrael).map { it.id }.toSet()
        for (i in 0..horizonDays) {
            val day = from.plusDays(i.toLong())
            val today = Holidays.on(day, inIsrael).filter { it.kind != HolidayKind.SHABBAT && (kinds == null || it.kind in kinds) }
            val ids = today.map { it.id }.toSet()
            today.filter { it.id !in previousIds }.forEach { out += JewishEvent(day, it, ChronoUnit.DAYS.between(from, day).toInt()) }
            previousIds = Holidays.on(day, inIsrael).map { it.id }.toSet() + ids
            if (out.size >= max) break
        }
        return out.take(max)
    }

    /** "היום" / "מחר" / "בעוד 3 ימים". */
    fun when_(daysUntil: Int, hebrew: Boolean): String = when {
        daysUntil <= 0 -> if (hebrew) "היום" else "today"
        daysUntil == 1 -> if (hebrew) "מחר" else "tomorrow"
        else -> if (hebrew) "בעוד $daysUntil ימים" else "in $daysUntil days"
    }

    /** `ראש חודש כסלו · בעוד 3 ימים`. */
    fun line(e: JewishEvent, hebrew: Boolean): String = "${e.holiday.name(hebrew)} · ${when_(e.daysUntil, hebrew)}"
}
