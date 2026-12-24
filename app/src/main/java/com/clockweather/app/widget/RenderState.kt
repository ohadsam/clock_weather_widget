package com.clockweather.app.widget

import com.clockweather.core.agenda.AgendaEvent
import com.clockweather.core.alarm.NextAlarm
import com.clockweather.core.weather.Forecast
import com.clockweather.core.widget.WidgetKind
import com.clockweather.core.widget.WidgetSettings
import java.time.Instant
import java.time.ZoneId

/** Everything one rendered frame of the widget depends on. Plain data: the renderer has no other inputs. */
data class RenderState(
    val settings: WidgetSettings,
    val kind: WidgetKind = WidgetKind.CLASSIC,
    val now: Instant,
    val zone: ZoneId,
    val hebrew: Boolean,
    val forecast: Forecast?,
    /** The next saved places shown beside the active one (weatherPlaceCount > 1); empty = the single-place panel. */
    val extraWeather: List<PlaceWeather> = emptyList(),
    val nextAlarm: NextAlarm?,
    val agenda: List<AgendaEvent>,
    val steps: Int? = null,
    /** What the music app is playing (null = no banner). */
    val music: com.clockweather.core.music.MusicNow? = null,
    /** Vehicles parked right now (FindMyCar), for the widget's parking row. */
    val parked: List<com.clockweather.core.parking.ParkedVehicle> = emptyList(),
    /** Texts of the active timers and the nearest date countdown (empty = no timer row); built by Snapshot at the render time. */
    val timerLines: List<String> = emptyList(),
    /** Shabbat / holiday / fast times per chosen place (empty = no times row). */
    val timesLines: List<String> = emptyList(),
    /** Flip animation: digits shown before the change and progress 0..1 (null = static). */
    val flipFrom: IntArray? = null,
    val flipProgress: Float = 1f,
    /** Weather loop time in ms since the loop started; -1 = show the still illustration. */
    val animMs: Long = -1L,
    /** Pocket watch lid: 0 = closed, 1 = fully open (default, the watch shows the time). */
    val lidOpen: Float = 1f,
    /** Opacity of the rotating banner text during a fade (1 = normal). */
    val fade: Float = 1f,
    /** The moment the rotating banners pick their item from (during a fade-out it is the previous slot); null = [now]. */
    val bannerNow: Instant? = null,
    /** True only when pushing to the real widget with the system TextClock on: the picture leaves the time out (the preview inside the app always draws it). */
    val nativeTime: Boolean = false,
)

/** One extra place of the multi-place weather panel. */
data class PlaceWeather(val name: String, val forecast: Forecast?)
