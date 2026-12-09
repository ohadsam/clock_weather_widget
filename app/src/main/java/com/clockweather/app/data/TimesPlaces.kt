package com.clockweather.app.data

import android.content.Context
import com.clockweather.core.sun.ShabbatTimes
import com.clockweather.core.widget.WidgetSettings
import java.time.Instant
import java.time.ZoneId

/** Shabbat / holiday / fast time lines for the places the owner chose (else the active place), each in that place's own time zone. Empty when nothing applies. */
object TimesPlaces {
    fun lines(ctx: Context, s: WidgetSettings, now: Instant, hebrew: Boolean): List<String> {
        val chosen = s.timesPlaceIds.mapNotNull { id -> s.places.firstOrNull { it.id == id } }.ifEmpty { listOfNotNull(s.places.firstOrNull { it.id == s.activePlaceId }) }
        return chosen.mapNotNull { p ->
            val zone: ZoneId = WeatherRepository.cached(ctx, p.id)?.zone ?: ZoneId.systemDefault()
            val local = now.atZone(zone)
            val l = ShabbatTimes.lines(local.toLocalDate(), local.toLocalTime(), p.lat, p.lon, zone, s.inIsrael, hebrew, s.use24h)
            if (l.isEmpty()) null else (if (chosen.size > 1) p.name + ": " else "") + l.joinToString("   ")
        }
    }
}
