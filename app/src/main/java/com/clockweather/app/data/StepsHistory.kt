package com.clockweather.app.data

import android.content.Context
import java.time.LocalDate

/** Daily step totals of the last 30 days, kept in private preferences (never leaves the phone); feeds the weekly goal ring and the streak. */
object StepsHistory {
    private const val PREFS = "steps_history"
    private const val KEEP_DAYS = 30L

    fun record(ctx: Context, day: LocalDate, steps: Int) {
        val all = load(ctx).toMutableMap()
        if (all[day] == steps) return
        all[day] = steps
        val keep = all.filterKeys { it.isAfter(day.minusDays(KEEP_DAYS)) }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("days", keep.entries.joinToString(";") { "${it.key}=${it.value}" }).apply()
    }

    fun load(ctx: Context): Map<LocalDate, Int> =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("days", "").orEmpty().split(';').mapNotNull {
            val (d, n) = it.split('=').takeIf { p -> p.size == 2 } ?: return@mapNotNull null
            runCatching { LocalDate.parse(d) to n.toInt() }.getOrNull()
        }.toMap()
}
