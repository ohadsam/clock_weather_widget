package com.clockweather.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.clockweather.app.R
import com.clockweather.app.data.SourceApps
import com.clockweather.app.widget.RenderState
import com.clockweather.core.agenda.Agenda
import com.clockweather.core.alarm.AlarmIndicator
import com.clockweather.core.clock.WorldClock
import com.clockweather.core.hebrew.HebrewDateFormat
import com.clockweather.core.hebrew.Holidays
import com.clockweather.core.sun.SunTimes
import com.clockweather.core.sun.Zmanim
import com.clockweather.core.weather.TempFormat
import kotlinx.coroutines.delay
import java.time.format.DateTimeFormatter
import java.util.Locale

/** One dashboard card: slides in (staggered, skipped in calm mode), tap opens the drill-down, an optional button opens the source app. */
@Composable
internal fun DashCard(
    index: Int, animate: Boolean, title: String, onClick: (() -> Unit)?,
    sourceLabel: String? = null, onSource: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit,
) {
    var shown by remember { mutableStateOf(!animate) }
    LaunchedEffect(Unit) { if (!shown) { delay(index * 80L); shown = true } }
    AnimatedVisibility(shown, enter = fadeIn(tween(400)) + slideInVertically(tween(400)) { it / 5 }) {
        Card(Modifier.fillMaxWidth().let { if (onClick != null) it.clickable(role = Role.Button, onClick = onClick) else it }) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                content()
                if (sourceLabel != null && onSource != null) OutlinedButton(onClick = onSource, modifier = Modifier.heightIn(min = 48.dp)) { Text(sourceLabel) }
            }
        }
    }
}

/** "Today and next": the day's holiday, weather, alarm, next events, timers, close special events and the evening's time marker in one list. */
@Composable
internal fun TodayTile(st: RenderState, index: Int, animate: Boolean) {
    val ctx = LocalContext.current
    val s = st.settings
    val tomorrowFirst = remember(st.now.epochSecond / 600, s.agendaCalendarIds) {
        if (!s.showAgenda || st.now.atZone(st.zone).hour < 18 || !com.clockweather.app.data.CalendarSource.granted(ctx)) null
        else com.clockweather.core.agenda.Agenda.tomorrowFirst(com.clockweather.app.data.CalendarSource.tomorrow(ctx, s.agendaCalendarIds, st.now, st.zone), st.now, st.zone)
    }
    val rows = remember(st.now.epochSecond / 30, s, tomorrowFirst) {
        val place = s.places.firstOrNull { it.id == s.activePlaceId }
        val day = st.forecast?.today(st.now)
        val cur = st.forecast?.current
        val weather = if (cur == null && day == null) null else listOfNotNull(
            cur?.let { TempFormat.short(it.tempC, s.fahrenheit) }, (cur?.sky ?: day?.sky)?.label(st.hebrew),
            day?.let { "${TempFormat.short(it.maxC, s.fahrenheit)} / ${TempFormat.short(it.minC, s.fahrenheit)}" }, st.forecast?.todayRemaining(st.now)?.rainChancePct?.let { "☂ $it%" },
        ).joinToString(" · ")
        val alarm = st.nextAlarm?.takeIf { AlarmIndicator.visible(it, st.now, 0, s.alarmPackage) }?.let { AlarmIndicator.label(it, st.now, st.zone, s.use24h, st.hebrew) }
        com.clockweather.core.dashboard.TodaySummary.rows(
            com.clockweather.core.dashboard.TodaySummary.Facts(
                st.now, st.zone, st.hebrew, s.inIsrael, s.use24h, day?.sunset?.toLocalTime(),
                place?.let { com.clockweather.core.sun.ShabbatMode.candleLightingOn(st.now.atZone(st.zone).toLocalDate(), it.lat, it.lon, st.zone, s.inIsrael) },
                st.agenda,
                if (s.showSpecialEvents) com.clockweather.app.data.SpecialEventsSource.upcoming(ctx, st.now, st.zone, 14) else emptyList(),
                com.clockweather.core.timers.TimerList.widgetLines(com.clockweather.app.data.TimerStore.items(ctx), st.now.toEpochMilli(), st.hebrew, 2),
                alarm, weather,
                tomorrowFirst,
            ),
        )
    }
    val speaker = rememberSpeaker(st.hebrew)
    DashCard(index, animate, DashTitles.of(com.clockweather.core.dashboard.DashTile.TODAY, st.hebrew), null,
        if (rows.isNotEmpty()) stringResource(R.string.read_my_day) else null,
        if (rows.isNotEmpty()) { { speaker(com.clockweather.app.widget.Speech.describe(st) + ". " + rows.joinToString(". ") { it.text }) } } else null,
    ) {
        if (rows.isEmpty()) Text(stringResource(R.string.today_nothing), style = MaterialTheme.typography.bodyMedium)
        rows.forEach { r ->
            Row(Modifier.fillMaxWidth().heightIn(min = 36.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(r.icon, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(end = 10.dp))
                Text(r.text, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
internal fun DateTile(st: RenderState, index: Int, animate: Boolean, onOpen: () -> Unit) {
    val s = st.settings
    val local = st.now.atZone(st.zone)
    val loc = if (st.hebrew) Locale("he") else Locale.ENGLISH
    val sunset = st.forecast?.today(st.now)?.sunset?.toLocalTime()
    val hd = HebrewDateFormat.hebrewDateAt(local.toLocalDate(), local.toLocalTime(), sunset, s.rollHebrewAtSunset)
    val holidays = Holidays.headline(local.toLocalDate(), s.inIsrael)
    DashCard(index, animate, DashTitles.of(com.clockweather.core.dashboard.DashTile.DATE, st.hebrew), onOpen) {
        Text(DateTimeFormatter.ofPattern(if (st.hebrew) "EEEE, d בMMMM yyyy" else "EEEE, d MMMM yyyy", loc).format(local), style = MaterialTheme.typography.titleLarge)
        Text(HebrewDateFormat.full(hd, st.hebrew), style = MaterialTheme.typography.bodyLarge)
        com.clockweather.core.hebrew.Omer.day(hd)?.let { Text(com.clockweather.core.hebrew.Omer.text(it, st.hebrew), style = MaterialTheme.typography.bodyMedium) }
        com.clockweather.core.hebrew.WeeklyPortion.label(local.toLocalDate(), s.inIsrael)?.takeIf { st.hebrew }?.let { Text("פרשת השבוע: $it", style = MaterialTheme.typography.bodyMedium) }
        if (holidays.isNotEmpty()) Text("✡ " + holidays.joinToString(" · ") { it.name(st.hebrew) }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
        // candle lighting, end of Shabbat / holiday, fast times: the same lines as the widget row, kept up to date by the minute
        val ctx = LocalContext.current
        val times = remember(st.now.epochSecond / 60, s.timesPlaceIds, s.activePlaceId, s.inIsrael, s.use24h) { com.clockweather.app.data.TimesPlaces.lines(ctx, s, st.now, st.hebrew) }
        times.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        Text(stringResource(R.string.day_browse_hint), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
internal fun WeatherTile(st: RenderState, index: Int, animate: Boolean, onOpen: () -> Unit) {
    val s = st.settings
    val f = st.forecast
    val day = f?.today(st.now)
    DashCard(index, animate, DashTitles.of(com.clockweather.core.dashboard.DashTile.WEATHER, st.hebrew), onOpen) {
        if (f == null || day == null) Text(stringResource(R.string.no_weather_yet), style = MaterialTheme.typography.bodyMedium)
        else androidx.compose.foundation.layout.Box {
          WeatherParticles(f.current?.sky ?: day.sky, animate && s.animateWeather, Modifier.matchParentSize())
          Row(verticalAlignment = Alignment.CenterVertically) {
            SkyIcon(f.current?.sky ?: day.sky, f.current?.isDay ?: true, sizeDp = 72, animate = animate && s.animateWeather)
            Column(Modifier.padding(start = 12.dp)) {
                Text(s.places.firstOrNull { it.id == s.activePlaceId }?.name ?: "", style = MaterialTheme.typography.bodyMedium)
                f.current?.let { Text(TempFormat.short(it.tempC, s.fahrenheit), style = MaterialTheme.typography.displaySmall) }
                Text("${TempFormat.short(day.maxC, s.fahrenheit)} / ${TempFormat.short(day.minC, s.fahrenheit)}" + (f.todayRemaining(st.now)?.rainChancePct?.let { "   ☂ $it%" } ?: ""), style = MaterialTheme.typography.bodyMedium)
                com.clockweather.core.weather.WeatherWords.widgetLines(f, st.now, s.fahrenheit, st.hebrew).let { w ->
                    w.first?.let { Text("☔ $it", style = MaterialTheme.typography.bodyMedium) }
                    w.second?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
                com.clockweather.core.weather.WeatherWarnings.of(day, f.hours.filter { it.time.toLocalDate() == day.date }, s.fahrenheit, st.hebrew).forEach { Text("⚠ " + it.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
                if (s.showAirQuality) com.clockweather.app.data.AirQualityRepository.cached(LocalContext.current)?.let { r -> com.clockweather.core.weather.AirQuality.line(r, st.hebrew)?.let { Text(it, style = MaterialTheme.typography.bodySmall) } }
            }
          }
        }
    }
}

@Composable
internal fun AlarmTile(st: RenderState, index: Int, animate: Boolean, onOpen: () -> Unit) {
    val ctx = LocalContext.current
    val alarm = st.nextAlarm?.takeIf { AlarmIndicator.visible(it, st.now, 0, st.settings.alarmPackage) }
    DashCard(index, animate, DashTitles.of(com.clockweather.core.dashboard.DashTile.ALARM, st.hebrew), onOpen, stringResource(R.string.open_alarm_app), { SourceApps.openAlarmApp(ctx) }) {
        Text(
            alarm?.let { "⏰ " + AlarmIndicator.label(it, st.now, st.zone, st.settings.use24h, st.hebrew) } ?: stringResource(R.string.no_alarm_soon),
            style = MaterialTheme.typography.titleLarge,
        )
    }
}

@Composable
internal fun AgendaTile(st: RenderState, index: Int, animate: Boolean, calendarAllowed: Boolean, onOpen: () -> Unit) {
    val ctx = LocalContext.current
    val events = Agenda.forToday(st.agenda, st.now, st.zone, true, st.settings.agendaHideAfterMin)
    DashCard(index, animate, DashTitles.of(com.clockweather.core.dashboard.DashTile.AGENDA, st.hebrew), onOpen, stringResource(R.string.open_calendar), { SourceApps.openCalendar(ctx) }) {
        when {
            !calendarAllowed -> Text(stringResource(R.string.calendar_not_allowed), style = MaterialTheme.typography.bodyMedium)
            events.isEmpty() -> Text(stringResource(R.string.no_events_today), style = MaterialTheme.typography.bodyMedium)
            else -> {
                events.take(3).forEach { Text(Agenda.bannerText(it, st.now, st.zone, st.settings.use24h, st.hebrew), style = MaterialTheme.typography.bodyLarge) }
                if (events.size > 3) Text("+${events.size - 3}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
internal fun JewishTile(st: RenderState, index: Int, animate: Boolean) {
    val events = com.clockweather.core.hebrew.JewishEvents.upcoming(st.now.atZone(st.zone).toLocalDate(), st.settings.inIsrael, 45, 6)
    DashCard(index, animate, DashTitles.of(com.clockweather.core.dashboard.DashTile.JEWISH, st.hebrew), null) {
        if (events.isEmpty()) Text(stringResource(R.string.no_jewish_events), style = MaterialTheme.typography.bodyMedium)
        events.forEach { Text(com.clockweather.core.hebrew.JewishEvents.line(it, st.hebrew), style = MaterialTheme.typography.bodyLarge) }
    }
}

@Composable
internal fun SunTile(st: RenderState, index: Int, animate: Boolean, onOpen: () -> Unit) {
    val s = st.settings
    val place = s.places.firstOrNull { it.id == s.activePlaceId }
    val date = st.now.atZone(st.zone).toLocalDate()
    val fmt = DateTimeFormatter.ofPattern(if (s.use24h) "HH:mm" else "h:mm a", Locale.ENGLISH)
    val sun = place?.let { SunTimes.compute(date, it.lat, it.lon, st.zone) }
    val z = place?.let { Zmanim.of(date, it.lat, it.lon, st.zone) }
    DashCard(index, animate, DashTitles.of(com.clockweather.core.dashboard.DashTile.SUN, st.hebrew), onOpen) {
        if (sun == null || z == null) Text(stringResource(R.string.no_place_hint), style = MaterialTheme.typography.bodyMedium)
        else {
            Text("☀↑ ${fmt.format(sun.sunrise)}    ☀↓ ${fmt.format(sun.sunset)}", style = MaterialTheme.typography.titleMedium)
            val extra = listOfNotNull(
                if (Zmanim.isCandleLightingDay(date, s.inIsrael)) "🕯 ${fmt.format(z.candleLighting)}" else null,
                z.nightfall?.let { "🌙 ${fmt.format(it)}" },
            )
            if (extra.isNotEmpty()) Text(extra.joinToString("    "), style = MaterialTheme.typography.bodyLarge)
            val appCtx = LocalContext.current
            val times = remember(st.now.epochSecond / 60, s) { com.clockweather.app.data.TimesPlaces.lines(appCtx, s, st.now, st.hebrew) }
            times.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
            val light = com.clockweather.core.sun.GoldenHour.of(sun.sunrise, sun.sunset)
            fun w(x: com.clockweather.core.sun.GoldenHour.Window) = "${fmt.format(x.from)}-${fmt.format(x.to)}"
            Text(stringResource(R.string.golden_hour) + ": " + w(light.morningGolden) + "  ·  " + w(light.eveningGolden), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.blue_hour) + ": " + w(light.morningBlue) + "  ·  " + w(light.eveningBlue), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun StepsTile(st: RenderState, index: Int, animate: Boolean, allowed: Boolean) {
    val steps = st.steps
    val shown by animateIntAsState(steps ?: 0, tween(if (animate) 900 else 0), label = "steps")
    DashCard(index, animate, DashTitles.of(com.clockweather.core.dashboard.DashTile.STEPS, st.hebrew), null) {
        if (steps == null || !allowed) Text(stringResource(R.string.steps_enable_hint), style = MaterialTheme.typography.bodyMedium)
        else {
            val ctx = LocalContext.current
            val today = st.now.atZone(st.zone).toLocalDate()
            val days = remember(steps) { com.clockweather.app.data.StepsHistory.load(ctx) + (today to steps) }
            val goal = st.settings.stepsDailyGoal
            val progress = com.clockweather.core.steps.StepGoal.weekProgress(days, today, goal)
            val streak = com.clockweather.core.steps.StepGoal.streak(days, today, goal)
            val ring = MaterialTheme.colorScheme.primary; val track = MaterialTheme.colorScheme.surfaceVariant
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.layout.Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                        val w = 9.dp.toPx()
                        drawArc(track, 0f, 360f, false, style = androidx.compose.ui.graphics.drawscope.Stroke(w), size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w), topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2))
                        drawArc(ring, -90f, 360f * progress, false, style = androidx.compose.ui.graphics.drawscope.Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round), size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w), topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2))
                    }
                    Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.titleSmall)
                }
                Column(Modifier.padding(start = 14.dp)) {
                    Text("👣 " + "%,d".format(shown), style = MaterialTheme.typography.displaySmall)
                    Text(stringResource(R.string.steps_week_goal, "%,d".format(goal * 7)), style = MaterialTheme.typography.bodySmall)
                    if (streak > 0) Text(stringResource(R.string.steps_streak, streak), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
internal fun WorldTile(st: RenderState, index: Int, animate: Boolean) {
    val lines = st.settings.clockZones().mapNotNull { WorldClock.line(st.now, st.zone, it, st.settings.use24h) }
    DashCard(index, animate, DashTitles.of(com.clockweather.core.dashboard.DashTile.WORLD, st.hebrew), null) {
        if (lines.isEmpty()) Text(stringResource(R.string.no_world_clocks), style = MaterialTheme.typography.bodyMedium)
        lines.forEach { l ->
            val shift = WorldClock.shiftText(l.dayShift, st.hebrew)
            Text("${l.label}  ${l.time}" + if (shift.isNotEmpty()) " ($shift)" else "", style = MaterialTheme.typography.bodyLarge)
        }
    }
}

internal object DashTitles {
    fun of(t: com.clockweather.core.dashboard.DashTile, hebrew: Boolean): String = if (hebrew) t.he else t.en
}

@Composable
internal fun WorldPlacesTile(st: RenderState, index: Int, animate: Boolean, onOpenWeather: (String) -> Unit, onAdd: () -> Unit) {
    val ctx = LocalContext.current
    val s = st.settings
    val tf = DateTimeFormatter.ofPattern(if (s.use24h) "HH:mm" else "h:mm a", Locale.ENGLISH)
    DashCard(index, animate, DashTitles.of(com.clockweather.core.dashboard.DashTile.WORLD_PLACES, st.hebrew), null, stringResource(R.string.add_world_place), onAdd) {
        if (s.worldPlaces.isEmpty()) Text(stringResource(R.string.world_places_hint), style = MaterialTheme.typography.bodyMedium)
        s.worldPlaces.forEach { p ->
            val f = remember(p.id, st.now.epochSecond / 60) { com.clockweather.app.data.WeatherRepository.cached(ctx, p.id) }
            val day = f?.today(st.now)
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button) { onOpenWeather(p.id) }, verticalAlignment = Alignment.CenterVertically) {
                if (f != null && day != null) SkyIcon(f.current?.sky ?: day.sky, f.current?.isDay ?: true, sizeDp = 44, animate = false)
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(p.name, style = MaterialTheme.typography.titleSmall)
                    if (day != null) Text("${TempFormat.short(day.maxC, s.fahrenheit)} / ${TempFormat.short(day.minC, s.fahrenheit)}" + (day.rainChancePct?.let { "   ☂ $it%" } ?: ""), style = MaterialTheme.typography.bodySmall)
                    else Text(stringResource(R.string.no_weather_yet), style = MaterialTheme.typography.bodySmall)
                }
                if (f != null) Column(horizontalAlignment = Alignment.End) {
                    Text(st.now.atZone(f.zone).format(tf), style = MaterialTheme.typography.titleMedium)
                    f.current?.let { Text(TempFormat.short(it.tempC, s.fahrenheit), style = MaterialTheme.typography.bodyLarge) }
                }
            }
        }
    }
}

@Composable
internal fun MapTile(st: RenderState, index: Int, animate: Boolean, onOpen: () -> Unit) {
    val s = st.settings
    DashCard(index, animate, DashTitles.of(com.clockweather.core.dashboard.DashTile.MAP, st.hebrew), onOpen, stringResource(R.string.open_map), onOpen) {
        Text(stringResource(R.string.map_tile_hint, s.places.size, s.worldPlaces.size), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun SpecialEventsTile(st: RenderState, index: Int, animate: Boolean) {
    val ctx = LocalContext.current
    val items = remember(st.now.epochSecond / 60) { com.clockweather.app.data.SpecialEventsSource.upcoming(ctx, st.now, st.zone, 60).take(6) }
    val installed = com.clockweather.app.data.SpecialEventsSource.installed(ctx)
    val hasCalendar = com.clockweather.app.data.SpecialEventsSource.calendarId(ctx) != null
    val open = com.clockweather.app.data.SpecialEventsSource.launchIntent(ctx)
    DashCard(
        index, animate, DashTitles.of(com.clockweather.core.dashboard.DashTile.SPECIAL_EVENTS, st.hebrew), null,
        if (installed && open != null) stringResource(R.string.open_special_events) else null,
        if (installed && open != null) { { runCatching { ctx.startActivity(open.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } } } else null,
    ) {
        when {
            !st.settings.showSpecialEvents -> Text(stringResource(R.string.special_events_off), style = MaterialTheme.typography.bodyMedium)
            items.isNotEmpty() -> items.forEach { Text(com.clockweather.core.agenda.SpecialEvents.text(it, st.hebrew), style = MaterialTheme.typography.bodyLarge) }
            hasCalendar -> Text(stringResource(R.string.no_special_events_soon), style = MaterialTheme.typography.bodyMedium)
            installed -> Text(stringResource(R.string.special_events_enable_hint), style = MaterialTheme.typography.bodyMedium)
            else -> Text(stringResource(R.string.special_events_missing), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun BedsideTile(st: RenderState, index: Int, animate: Boolean, onOpen: () -> Unit) {
    DashCard(index, animate, DashTitles.of(com.clockweather.core.dashboard.DashTile.BEDSIDE, st.hebrew), onOpen, stringResource(R.string.open_bedside), onOpen) {
        Text(stringResource(R.string.bedside_hint), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun ParkingTile(st: RenderState, index: Int, animate: Boolean, onPermission: () -> Unit) {
    val ctx = LocalContext.current
    val installed = com.clockweather.app.data.FindMyCarSource.installed(ctx)
    val granted = com.clockweather.app.data.FindMyCarSource.granted(ctx)
    val items = remember(st.now.epochSecond / 60, granted) { com.clockweather.app.data.FindMyCarSource.parked(ctx) }
    val open = com.clockweather.app.data.FindMyCarSource.launchIntent(ctx)
    DashCard(
        index, animate, DashTitles.of(com.clockweather.core.dashboard.DashTile.PARKING, st.hebrew), null,
        if (installed && open != null) stringResource(R.string.open_findmycar) else null,
        if (installed && open != null) { { runCatching { ctx.startActivity(open.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } } } else null,
    ) {
        when {
            !installed -> {
                Text(stringResource(R.string.parking_missing), style = MaterialTheme.typography.bodyMedium)
                com.clockweather.core.update.OurApps.byId("find-my-car")?.let { OurAppRow(it, st.hebrew, compact = true) }
            }
            !granted -> {
                var asked by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                val defined = com.clockweather.app.data.FindMyCarSource.permissionDefined(ctx)
                Text(stringResource(if (!defined) R.string.parking_update_findmycar else if (asked) R.string.parking_blocked_help else R.string.parking_allow_hint), style = MaterialTheme.typography.bodyMedium)
                if (!defined) {
                    if (open != null) Button(onClick = { runCatching { ctx.startActivity(open.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.open_findmycar)) }
                    com.clockweather.core.update.OurApps.byId("find-my-car")?.let { OurAppRow(it, st.hebrew, compact = true) }
                } else if (!asked) Button(onClick = { asked = true; onPermission() }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.parking_allow)) }
                else Button(onClick = { runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + ctx.packageName)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.open_app_settings)) }
            }
            items.isEmpty() -> Text(stringResource(R.string.parking_none), style = MaterialTheme.typography.bodyMedium)
            else -> items.forEach { v ->
                Text(com.clockweather.core.parking.ParkedVehicles.title(v) + com.clockweather.core.parking.ParkedVehicles.age(v, st.now.toEpochMilli(), st.hebrew).let { if (it.isEmpty()) "" else " · $it" }, style = MaterialTheme.typography.titleSmall)
                Text(com.clockweather.core.parking.ParkedVehicles.where(v, st.hebrew), style = MaterialTheme.typography.bodyMedium)
                com.clockweather.core.parking.ParkedReminder.geoUri(v)?.let { uri ->
                    OutlinedButton(onClick = { runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(uri)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.navigate_to_car)) }
                }
            }
        }
    }
}

/** Reads a sentence aloud with the phone's own text-to-speech (nothing leaves the device); one engine per card, shut down when it leaves the screen. */
@Composable
internal fun rememberSpeaker(hebrew: Boolean): (String) -> Unit {
    val ctx = LocalContext.current
    val tts = remember { arrayOfNulls<android.speech.tts.TextToSpeech>(1) }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { tts[0]?.shutdown(); tts[0] = null } }
    return { text ->
        val speak = { e: android.speech.tts.TextToSpeech -> e.speak(text, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "day") }
        val ready = tts[0]
        if (ready != null) speak(ready)
        else {
            var engine: android.speech.tts.TextToSpeech? = null
            engine = android.speech.tts.TextToSpeech(ctx.applicationContext) { status ->
                val e = engine
                if (status == android.speech.tts.TextToSpeech.SUCCESS && e != null) {
                    e.language = if (hebrew) java.util.Locale("he") else java.util.Locale.ENGLISH
                    tts[0] = e; speak(e)
                }
            }
        }
    }
}
