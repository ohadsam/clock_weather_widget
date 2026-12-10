package com.clockweather.app.data

import android.content.Context
import com.clockweather.core.widget.WidgetSettings

/** Persists WidgetSettings as one sanitised JSON string. Knows nothing about the UI or the widget. */
object SettingsStore {
    private const val PREFS = "settings"
    private const val KEY = "json"

    /** Loads settings; the "my location" place gets the phone's real coordinates, so every time/sun calculation uses where the owner is. */
    fun load(ctx: Context): WidgetSettings {
        val s = WidgetSettings.decode(ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null))
        if (s.places.none { it.isCurrent }) return s
        val loc = LocationSource.lastOrSaved(ctx) ?: return s
        return s.copy(places = s.places.map { if (it.isCurrent) it.copy(lat = loc.first, lon = loc.second) else it })
    }

    fun save(ctx: Context, s: WidgetSettings) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, WidgetSettings.encode(s)).apply()
    }
}
