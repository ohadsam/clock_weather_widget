package com.clockweather.core.steps

import java.time.LocalDate

/** Weekly step goal maths over a map of daily totals (kept on the phone). Pure: today is a parameter. */
object StepGoal {
    const val DEFAULT_DAILY = 8000

    /** The last seven days ending today, oldest first; a missing day counts as 0. */
    fun week(days: Map<LocalDate, Int>, today: LocalDate): List<Int> = (6 downTo 0).map { days[today.minusDays(it.toLong())] ?: 0 }

    /** Share of the weekly goal (7 x daily) reached, 0..1 (capped), for the ring. */
    fun weekProgress(days: Map<LocalDate, Int>, today: LocalDate, daily: Int): Float {
        if (daily <= 0) return 0f
        return (week(days, today).sum().toFloat() / (daily * 7f)).coerceIn(0f, 1f)
    }

    /** Consecutive days that reached [daily]; an unfinished today does not break the streak. */
    fun streak(days: Map<LocalDate, Int>, today: LocalDate, daily: Int): Int {
        if (daily <= 0) return 0
        var n = 0
        var d = if ((days[today] ?: 0) >= daily) today else today.minusDays(1)
        while ((days[d] ?: 0) >= daily) { n++; d = d.minusDays(1) }
        return n
    }
}
