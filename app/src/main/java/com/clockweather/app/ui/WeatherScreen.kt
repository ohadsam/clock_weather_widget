package com.clockweather.app.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import com.clockweather.core.weather.WeatherWords
import com.clockweather.core.weather.DayForecast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.clockweather.app.R
import com.clockweather.app.data.WeatherRepository
import com.clockweather.app.data.WeatherWorker
import com.clockweather.app.widget.Snapshot
import com.clockweather.core.clock.Freshness
import com.clockweather.core.weather.DayChart
import com.clockweather.core.weather.Forecast
import com.clockweather.core.weather.HourPoint
import com.clockweather.core.weather.Metric
import com.clockweather.core.weather.TempFormat
import com.clockweather.core.weather.WeatherOutlook
import com.clockweather.core.widget.PlaceSetting
import com.clockweather.core.widget.WidgetSettings
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Weather in the app: every saved place is a page (swipe, or tap a place chip), and each page shows the current weather, a day picker,
 * an animated hourly chart that can be switched between temperature, rain and humidity, and the hour-by-hour list with all three.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WeatherScreen(s: WidgetSettings, startPlaceId: String?, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val places = s.places + s.worldPlaces
    Column(Modifier.fillMaxHeight()) {
        ScreenHeader(stringResource(R.string.weather_details), stringResource(R.string.back), onBack) {
            IconButton(onClick = { WeatherWorker.refreshNow(ctx) }) { Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.refresh)) }
        }
        if (places.isEmpty()) {
            EmptyWeather()
            return@Column
        }
        // page 0 = the week chart (all places on one graph); the places follow
        val start = places.indexOfFirst { it.id == (startPlaceId ?: s.activePlaceId) }.coerceAtLeast(0) + 1
        val pager = rememberPagerState(initialPage = start) { places.size + 1 }
        ChipRow(listOf(0 to stringResource(R.string.week_chip)) + places.mapIndexed { i, p -> (i + 1) to p.name }, { it == pager.currentPage }, { scope.launch { pager.animateScrollToPage(it) } })
        HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth(), key = { if (it == 0) "week" else places[it - 1].id }) { page ->
            if (page == 0) WeekChartPage(s) else PlaceForecast(places[page - 1], s)
        }
    }
}

@Composable
private fun EmptyWeather() {
    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Image(painterResource(R.drawable.spot_offline), contentDescription = null, modifier = Modifier.height(150.dp))
        Text(stringResource(R.string.no_weather_yet), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun PlaceForecast(place: PlaceSetting, s: WidgetSettings) {
    val ctx = LocalContext.current
    val hebrew = Snapshot.isHebrew(ctx, s.language)
    val forecast = remember(place.id) { WeatherRepository.cached(ctx, place.id) }
    if (forecast == null || forecast.days.isEmpty()) { EmptyWeather(); return }
    // open on TODAY (a cache from last night may still start with yesterday)
    val todayIndex = forecast.days.indexOfFirst { it.date == LocalDate.now(forecast.zone) }.coerceAtLeast(0)
    var dayIndex by rememberSaveable(place.id, todayIndex) { mutableIntStateOf(todayIndex) }
    var metricName by rememberSaveable(place.id) { mutableStateOf(Metric.TEMP.name) }
    val metric = Metric.valueOf(metricName)
    val day = forecast.days[dayIndex.coerceIn(0, forecast.days.lastIndex)]
    val hours = forecast.hoursOf(day.date)
    val now = remember { LocalDateTime.now(forecast.zone) }
    val series = remember(place.id, dayIndex, metric, s.fahrenheit) { DayChart.series(hours, metric, s.fahrenheit) }
    val dayFmt = DateTimeFormatter.ofPattern("EEE d/M", if (hebrew) Locale("he") else Locale.ENGLISH)
    val metricColor = when (metric) { Metric.TEMP -> Color(0xFFFF9800); Metric.RAIN -> Color(0xFF4FA3E0); Metric.PRECIP -> Color(0xFF2E7DC4); Metric.HUMIDITY -> Color(0xFF26A69A); Metric.UV -> Color(0xFF8E5BD6); Metric.WIND -> Color(0xFF607D8B) }

    LazyColumn(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
        item { SummaryCard(place, forecast, dayIndex, s, hebrew) }
        item { ChipRow(forecast.days.mapIndexed { i, d -> i to d.date.format(dayFmt) }, { it == dayIndex }, { dayIndex = it }) }
        item {
            ChipRow(
                listOf(Metric.TEMP to R.string.metric_temp, Metric.RAIN to R.string.metric_rain, Metric.PRECIP to R.string.metric_precip, Metric.HUMIDITY to R.string.metric_humidity, Metric.UV to R.string.metric_uv, Metric.WIND to R.string.metric_wind).map { it.first.name to stringResource(it.second) },
                { it == metricName }, { metricName = it },
            )
        }
        item {
            Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                if (hours.isEmpty()) Text(stringResource(R.string.no_hours), Modifier.padding(16.dp))
                else HourChart(series, DayChart.nowIndex(hours, now), metricColor, animKey = Triple(place.id, dayIndex, metric))
            }
        }
        if (forecast.fetchedAtEpochSec > 0) item {
            Text(
                stringResource(R.string.updated_ago, Freshness.label(Freshness.ageMinutes(forecast.fetchedAtEpochSec, System.currentTimeMillis() / 1000), hebrew)),
                Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodySmall,
            )
        }
        items(hours) { h -> HourRow(h, s.fahrenheit, hebrew) }
        item { WordsLegend() }
    }
}

private fun levelColor(l: WeatherWords.Level): Color = when (l) {
    WeatherWords.Level.CALM -> Color(0xFF7A8794)
    WeatherWords.Level.NOTICE -> Color(0xFFE5A100)
    WeatherWords.Level.STRONG -> Color(0xFFF06A00)
    WeatherWords.Level.SEVERE -> Color(0xFFD32F2F)
}

/** One line of "icon, colour dot, words": the dot colour says how much attention the condition deserves (grey calm, yellow notice, orange strong, red severe). */
@Composable
private fun ConditionRow(icon: String, text: String, level: WeatherWords.Level, detail: String? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.Top) {
        Text(icon, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(26.dp))
        Text("●", color = levelColor(level), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(end = 6.dp))
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.bodyMedium, fontWeight = if (level >= WeatherWords.Level.STRONG) androidx.compose.ui.text.font.FontWeight.Bold else null)
            if (!detail.isNullOrBlank()) Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
        }
    }
}

/** What the day brings in words: rain / snow (strength, amount, chance, the strongest hour), wind and heat (now and the day's peak). */
@Composable
private fun ConditionsBlock(f: Forecast, day: DayForecast, dayIndex: Int, cur: com.clockweather.core.weather.CurrentWeather?, s: WidgetSettings, hebrew: Boolean) {
    val hours = f.hoursOf(day.date)
    val precip = WeatherWords.ofDayPrecipitation(day, hours, hebrew)
    val none = stringResource(R.string.no_precipitation)
    ConditionRow("☔", precip?.text ?: none, precip?.level ?: WeatherWords.Level.CALM, precip?.detail)
    val peakWind = hours.filter { it.windKmh != null }.maxByOrNull { it.windKmh!! }
    val windNow = cur?.windKmh?.let { WeatherWords.wind(it, hebrew) to WeatherWords.windText(it, hebrew) }
    val windPeak = peakWind?.let { WeatherWords.wind(it.windKmh, hebrew) to (WeatherWords.windText(it.windKmh, hebrew) + (if (hebrew) " ב-" else " at ") + "%02d:00".format(it.time.hour)) }
    val nowLabel = stringResource(R.string.cond_now); val peakLabel = stringResource(R.string.cond_peak)
    val windText = listOfNotNull(windNow?.second?.let { "$nowLabel: $it" }, windPeak?.second?.let { "$peakLabel: $it" }).joinToString("\n").ifEmpty { null }
    if (windText != null) ConditionRow("💨", windText, maxOf(windNow?.first?.level ?: WeatherWords.Level.CALM, windPeak?.first?.level ?: WeatherWords.Level.CALM))
    val hot = hours.maxByOrNull { it.feelsC ?: it.tempC }
    val heatNow = cur?.let { WeatherWords.heat(it.tempC, it.feelsLikeC, it.humidityPct, it.sky, hebrew)?.let { w -> w to (w.text + (it.feelsLikeC?.let { fl -> " · " + stringResource(R.string.feels_like) + " " + TempFormat.short(fl, s.fahrenheit) } ?: "")) } }
    val heatPeak = hot?.let { WeatherWords.heat(it.tempC, it.feelsC, it.humidityPct, it.sky, hebrew)?.let { w -> w to (w.text + " · " + TempFormat.short(it.feelsC ?: it.tempC, s.fahrenheit) + (if (hebrew) " ב-" else " at ") + "%02d:00".format(it.time.hour)) } }
    val heatText = listOfNotNull(if (dayIndex == 0) heatNow?.second?.let { "$nowLabel: $it" } else null, heatPeak?.second?.let { "$peakLabel: $it" }).joinToString("\n").ifEmpty { null }
    if (heatText != null) ConditionRow("🌡", heatText, maxOf(if (dayIndex == 0) heatNow?.first?.level ?: WeatherWords.Level.CALM else WeatherWords.Level.CALM, heatPeak?.first?.level ?: WeatherWords.Level.CALM))
}

/** The scales behind the words, so "light rain" or "strong wind" can be read as numbers. */
@Composable
private fun WordsLegend() {
    var open by rememberSaveable { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { open = !open }, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.legend_title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text(if (open) "▴" else "▾", style = MaterialTheme.typography.titleMedium)
            }
            if (open) {
                Text(stringResource(R.string.legend_rain), style = MaterialTheme.typography.bodySmall)
                Text(stringResource(R.string.legend_wind), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                Text(stringResource(R.string.legend_heat), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                Text(stringResource(R.string.legend_dots), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
private fun SummaryCard(place: PlaceSetting, f: Forecast, dayIndex: Int, s: WidgetSettings, hebrew: Boolean) {
    val day = f.days[dayIndex.coerceIn(0, f.days.lastIndex)]
    val cur = f.current?.takeIf { dayIndex == 0 }
    Card(Modifier.fillMaxWidth().padding(12.dp)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            SkyIcon(cur?.sky ?: day.sky, cur?.isDay ?: true, sizeDp = 88, animate = s.animateWeather && !s.calmAnimations)
            Column(Modifier.padding(start = 16.dp)) {
                Text(place.name, style = MaterialTheme.typography.titleMedium)
                if (cur != null) Text(TempFormat.short(cur.tempC, s.fahrenheit), style = MaterialTheme.typography.displaySmall)
                Text("${stringResource(R.string.max_min)}: ${TempFormat.short(day.maxC, s.fahrenheit)} / ${TempFormat.short(day.minC, s.fahrenheit)}", style = MaterialTheme.typography.bodyLarge)
                Text(WeatherOutlook.text(WeatherOutlook.of(day, s.rainLikelyFromPct), day.rainChancePct, hebrew), style = MaterialTheme.typography.bodyMedium)
                val rise = day.sunrise?.toLocalTime(); val set = day.sunset?.toLocalTime()
                if (rise != null && set != null) Text("☀↑ $rise   ☀↓ $set", style = MaterialTheme.typography.bodySmall)
                cur?.humidityPct?.let { Text("💧 $it%", style = MaterialTheme.typography.bodySmall) }
                cur?.feelsLikeC?.let { Text("${stringResource(R.string.feels_like)} ${TempFormat.short(it, s.fahrenheit)} · ${com.clockweather.core.weather.Comfort.word(it, hebrew)}", style = MaterialTheme.typography.bodyMedium) }
                f.hoursOf(day.date).mapNotNull { it.uvIndex }.maxOrNull()?.let { Text("UV ${Math.round(it)} · ${com.clockweather.core.weather.Comfort.uvWord(it, hebrew)}", style = MaterialTheme.typography.bodySmall) }
                ConditionsBlock(f, day, dayIndex, cur, s, hebrew)
                val ctx = androidx.compose.ui.platform.LocalContext.current
                androidx.compose.material3.TextButton(onClick = { com.clockweather.app.data.SourceApps.openUrl(ctx, "https://www.windy.com/?rain,${place.lat},${place.lon},8") }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.rain_radar)) }
            }
        }
    }
}

@Composable
private fun HourRow(h: HourPoint, fahrenheit: Boolean, hebrew: Boolean) {
    val words = remember(h, hebrew) { WeatherWords.ofHour(h, hebrew) }
    Column(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("%02d:00".format(h.time.hour), Modifier.width(56.dp), style = MaterialTheme.typography.bodyLarge)
            SkyIcon(h.sky, h.isDay, sizeDp = 32)
            Text(TempFormat.short(h.tempC, fahrenheit), Modifier.width(52.dp).padding(start = 8.dp), style = MaterialTheme.typography.titleMedium)
            MiniBar(Modifier.weight(1f).padding(horizontal = 6.dp), "☂", h.rainChancePct, Color(0xFF4FA3E0))
            MiniBar(Modifier.weight(1f), "💧", h.humidityPct, Color(0xFF26A69A))
        }
        // the same words as the day summary, for this hour: rain / snow strength and amount, wind, how the temperature feels
        val muted = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
        val text = androidx.compose.ui.text.buildAnnotatedString {
            fun seg(icon: String, t: String?, level: WeatherWords.Level) {
                if (t == null) return
                if (length > 0) append("   ")
                pushStyle(androidx.compose.ui.text.SpanStyle(color = levelColor(level))); append("● "); pop()
                append("$icon $t")
            }
            seg("☂", words.precipitation, words.precipLevel); seg("💨", words.wind, words.windLevel); seg("🌡", words.heat, words.heatLevel)
        }
        if (text.isNotEmpty()) Text(text, Modifier.padding(start = 56.dp, top = 2.dp), style = MaterialTheme.typography.bodySmall, color = muted)
    }
}

@Composable
private fun MiniBar(modifier: Modifier, icon: String, pct: Int?, color: Color) {
    Column(modifier) {
        Text("$icon ${pct ?: "–"}%", style = MaterialTheme.typography.bodySmall)
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(color.copy(alpha = 0.18f))) {
            Box(Modifier.fillMaxWidth(((pct ?: 0) / 100f).coerceIn(0f, 1f)).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(color))
        }
    }
}
