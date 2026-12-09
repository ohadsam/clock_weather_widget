package com.clockweather.app.data

import android.content.Context
import com.clockweather.app.R
import com.clockweather.core.weather.WeatherWarnings
import com.clockweather.core.widget.QuietHours
import com.clockweather.core.widget.WidgetSettings
import java.time.Instant
import java.time.ZoneId

/** After a weather refresh: if the owner turned it on, post at most one notification a day about heat, strong wind or high UV today at the active place. */
object WeatherWarningAlerts {
    private const val PREFS = "weather_warning"

    fun check(ctx: Context, s: WidgetSettings, now: Instant = Instant.now()) {
        if (!s.weatherWarnings || !Notifier.canPost(ctx)) return
        val place = s.places.firstOrNull { it.id == s.activePlaceId } ?: return
        val f = WeatherRepository.cached(ctx, place.id) ?: return
        val zone = ZoneId.systemDefault()
        val local = now.atZone(zone)
        if (QuietHours.isQuiet(s.quietHoursEnabled, s.quietFromHour, s.quietToHour, local.toLocalTime())) return
        if (s.shabbatMode && com.clockweather.core.sun.ShabbatMode.isActive(local.toLocalDate(), local.toLocalTime(), place.lat, place.lon, zone, s.inIsrael)) return
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = local.toLocalDate().toString()
        if (prefs.getString("day", null) == today) return
        val day = f.today(now)
        val hebrew = com.clockweather.app.widget.Snapshot.isHebrew(ctx, s.language)
        val warnings = WeatherWarnings.of(day, f.hours.filter { it.time.toLocalDate() == day?.date }, s.fahrenheit, hebrew)
        if (warnings.isEmpty()) return
        val title = (if (hebrew) "אזהרת מזג אוויר ב" else "Weather warning in ") + place.name
        Notifier.post(ctx, Notifier.CH_WARNING, 4003, title, warnings.joinToString(" · ") { it.text }, "weather", R.string.channel_warning)
        prefs.edit().putString("day", today).apply()
    }
}
