package com.clockweather.app.data

import android.content.Context
import com.clockweather.app.R
import com.clockweather.core.parking.ParkedReminder
import com.clockweather.core.parking.ParkedVehicles
import com.clockweather.core.widget.WidgetSettings

/** After each weather refresh (every 30 min): one notification per parking once it has lasted the hours the owner chose. Opt-in (0 = off). */
object ParkingReminder {
    private const val PREFS = "parking_reminder"

    fun check(ctx: Context, s: WidgetSettings, nowMs: Long = System.currentTimeMillis()) {
        if (s.parkedReminderHours <= 0 || !Notifier.canPost(ctx)) return
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val hebrew = com.clockweather.app.widget.Snapshot.isHebrew(ctx, s.language)
        for (v in FindMyCarSource.parked(ctx)) {
            val key = "since_" + v.name.hashCode()
            val last = prefs.getLong(key, -1L).takeIf { it >= 0 }
            if (!ParkedReminder.due(v, nowMs, s.parkedReminderHours, last)) continue
            val title = ctx.getString(R.string.parking_reminder_title, ParkedVehicles.title(v))
            Notifier.post(ctx, Notifier.CH_WARNING, 4100 + (v.name.hashCode() and 0xFF), title, ParkedVehicles.where(v, hebrew), "home", R.string.channel_warning)
            prefs.edit().putLong(key, v.sinceMs ?: 0L).apply()
        }
    }
}
