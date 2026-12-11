package com.clockweather.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.clockweather.app.R
import com.clockweather.app.data.WeatherRepository
import com.clockweather.app.widget.Snapshot
import com.clockweather.core.clock.Freshness
import com.clockweather.core.weather.DayMark
import com.clockweather.core.weather.TempFormat
import com.clockweather.core.weather.WeekChart
import com.clockweather.core.weather.WeekModel
import com.clockweather.core.widget.WidgetSettings
import java.time.LocalDate

private val LINE_COLORS = listOf(Color(0xFFFF9800), Color(0xFF29B6F6), Color(0xFF66BB6A), Color(0xFFAB47BC), Color(0xFFEF5350))

/**
 * The week at a glance: an animated chart of the next seven days for one or several saved places on the same axis (temperature band or
 * chance of rain), the days that matter marked on it (rain, heat, cold), a tap on a day for the exact numbers, and plain advice.
 * Every number comes straight from the cached forecast; days beyond the forecast stay empty and later days are drawn dashed.
 */
@Composable
fun WeekChartPage(s: WidgetSettings) {
    val ctx = LocalContext.current
    val hebrew = Snapshot.isHebrew(ctx, s.language)
    val all = remember(s.places, s.worldPlaces) { (s.places + s.worldPlaces).take(8) }
    // default: up to three saved places; the choice survives rotation
    var chosenIds by rememberSaveable { mutableStateOf(all.take(3).joinToString(",") { it.id }) }
    val chosen = chosenIds.split(',').filter { id -> all.any { it.id == id } }.toSet()
    var metric by rememberSaveable { mutableStateOf("temp") }
    var selectedDay by rememberSaveable { mutableIntStateOf(0) }
    val today = remember { LocalDate.now() }
    var reload by remember { mutableIntStateOf(0) }
    val forecasts = remember(chosenIds, reload) { all.filter { it.id in chosen }.map { it to WeatherRepository.cached(ctx, it.id) } }
    val model = remember(chosenIds, reload) { WeekChart.build(forecasts.map { (p, f) -> Triple(p.id, p.name, f) }, today) }
    val nowSec = System.currentTimeMillis() / 1000
    // an older cache holds only three days: fetch the full week once, then re-read the cache a few times while it arrives
    val short = !model.isEmpty && model.series.any { it.knownDays < 6 }
    LaunchedEffect(short, chosenIds) {
        if (short) { com.clockweather.app.data.WeatherWorker.refreshNow(ctx); repeat(8) { kotlinx.coroutines.delay(4000); reload++ } }
    }

    LazyColumn(Modifier.fillMaxWidth(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { Text(stringResource(R.string.week_title), Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.titleMedium) }
        item {
            Column(Modifier.padding(horizontal = 12.dp)) {
                Text(stringResource(R.string.week_places), style = MaterialTheme.typography.labelLarge)
                ChipRow(all.map { it.id to it.name }, { it in chosen }, { id ->
                    val next = if (id in chosen) chosen - id else (chosen + id)
                    chosenIds = all.filter { it.id in next }.take(5).joinToString(",") { it.id }
                })
                ChipRow(listOf("temp" to stringResource(R.string.metric_temp), "rain" to stringResource(R.string.week_rain_chance)), { it == metric }, { metric = it })
            }
        }
        if (model.isEmpty) item { Text(stringResource(R.string.week_no_data), Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium) }
        else {
            item {
                Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Column(Modifier.padding(vertical = 8.dp)) {
                        WeekCanvas(model, metric == "rain", s.fahrenheit, hebrew, today, selectedDay, WeekChart.advice(model, today, s.fahrenheit, hebrew).joinToString(". ")) { selectedDay = it }
                        // legend
                        Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            model.series.forEachIndexed { i, ser ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(10.dp).clip(CircleShape).background(LINE_COLORS[i % LINE_COLORS.size]))
                                    Text(" " + ser.name, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
            // exact numbers of the tapped day: nothing is hidden behind the drawing
            item {
                val d = selectedDay.coerceIn(0, model.dates.lastIndex)
                Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(WeekChart.dayName(model.dates[d], today, hebrew) + " · " + model.dates[d].format(java.time.format.DateTimeFormatter.ofPattern("d/M")) + if (WeekChart.lowConfidence(d)) "  ·  " + stringResource(R.string.week_less_certain) else "", style = MaterialTheme.typography.titleSmall)
                        model.series.forEach { ser ->
                            val mx = ser.maxC[d]; val mn = ser.minC[d]
                            val txt = if (mx == null || mn == null) stringResource(R.string.week_no_forecast_day) else
                                "${TempFormat.short(mn, s.fahrenheit)} – ${TempFormat.short(mx, s.fahrenheit)}   💧 ${ser.rainPct[d] ?: 0}%" + (ser.rainMm[d]?.takeIf { it >= 0.1 }?.let { "  (${"%.1f".format(java.util.Locale.ENGLISH, it)} mm)" } ?: "") +
                                    ser.marks[d].joinToString("") { when (it) { DayMark.RAIN -> " 🌧"; DayMark.HEAT -> " 🔥"; DayMark.EXTREME_HEAT -> " 🔥🔥"; DayMark.COLD -> " 🥶" } }
                            Text(if (model.series.size > 1) "${ser.name}: $txt" else txt, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.week_advice), style = MaterialTheme.typography.titleSmall)
                        WeekChart.advice(model, today, s.fahrenheit, hebrew).forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    }
                }
            }
            // the same week as a table, one block per place, a little more detailed than the chart
            item { WeekTable(model, today, s.fahrenheit, hebrew) }
            // how fresh each forecast is, and a warning when it is old
            item {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    forecasts.forEach { (p, f) ->
                        if (f != null) {
                            val stale = WeekChart.isStale(f.fetchedAtEpochSec, nowSec)
                            val age = Freshness.label(Freshness.ageMinutes(f.fetchedAtEpochSec, nowSec), hebrew)
                            Text(p.name + ": " + stringResource(R.string.updated_ago, age) + if (stale) "  ⚠ " + stringResource(R.string.week_stale) else "", style = MaterialTheme.typography.bodySmall,
                                color = if (stale) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                        } else Text(p.name + ": " + stringResource(R.string.week_no_data_place), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    Text(stringResource(R.string.week_source), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                }
            }
        }
    }
}

@Composable
private fun WeekCanvas(model: WeekModel, rain: Boolean, fahrenheit: Boolean, hebrew: Boolean, today: LocalDate, selected: Int, description: String, onSelect: (Int) -> Unit) {
    val progress = remember(model, rain) { Animatable(0f) }
    LaunchedEffect(model, rain) { progress.snapTo(0f); progress.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
    val ink = MaterialTheme.colorScheme.onSurface
    val grid = ink.copy(alpha = 0.12f)
    val paint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textAlign = android.graphics.Paint.Align.CENTER } }
    val n = model.dates.size
    Canvas(Modifier.fillMaxWidth().height(300.dp).semantics { contentDescription = description }.pointerInput(n, hebrew) {
        detectTapGestures { pos ->
            val padL = 28.dp.toPx(); val padR = 28.dp.toPx(); val w = size.width - padL - padR
            val col = ((pos.x - padL) / (w / n)).toInt().coerceIn(0, n - 1)
            onSelect(if (hebrew) n - 1 - col else col)
        }
    }) {
        val padL = 28.dp.toPx(); val padR = 28.dp.toPx(); val top = 62.dp.toPx(); val bottom = size.height - 44.dp.toPx()
        val plotW = size.width - padL - padR
        val colW = plotW / n
        // in Hebrew the week runs right to left, like the rest of the screen
        fun x(i: Int) = padL + colW * ((if (hebrew) n - 1 - i else i) + 0.5f)
        fun yT(c: Double) = bottom - ((bottom - top) * ((c - model.axisMinC) / (model.axisMaxC - model.axisMinC))).toFloat()
        fun yR(pct: Int) = bottom - (bottom - top) * pct.coerceIn(0, 100) / 100f
        val p = progress.value
        // selected day highlight
        drawRoundRect(ink.copy(alpha = 0.07f), Offset(x(selected.coerceIn(0, n - 1)) - colW / 2f, top - 8.dp.toPx()), Size(colW, bottom - top + 8.dp.toPx()), CornerRadius(8.dp.toPx()))
        // grid + axis labels
        paint.color = ink.copy(alpha = 0.6f).toArgb(); paint.textSize = 10.dp.toPx(); paint.textAlign = android.graphics.Paint.Align.CENTER
        for (k in 0..3) {
            val f = k / 3f
            val yy = bottom - (bottom - top) * f
            drawLine(grid, Offset(padL, yy), Offset(size.width - padR, yy), strokeWidth = 1.dp.toPx())
            val label = if (rain) "${(f * 100).toInt()}%" else TempFormat.short(model.axisMinC + (model.axisMaxC - model.axisMinC) * f, fahrenheit)
            drawIntoCanvas { it.nativeCanvas.drawText(label, if (hebrew) size.width - 14.dp.toPx() else 14.dp.toPx(), yy + 3.dp.toPx(), paint) }
        }
        if (rain) {
            val groups = model.series.size
            val barW = (colW * 0.78f) / groups
            model.series.forEachIndexed { si, ser ->
                val color = LINE_COLORS[si % LINE_COLORS.size]
                for (i in 0 until n) {
                    val pct = ser.rainPct[i] ?: continue
                    val h = (bottom - yR(pct)) * p
                    val left = x(i) - colW * 0.39f + barW * (if (hebrew) groups - 1 - si else si)
                    drawRoundRect(color.copy(alpha = if (WeekChart.lowConfidence(i)) 0.45f else 0.9f), Offset(left, bottom - h), Size(barW * 0.88f, h.coerceAtLeast(1f)), CornerRadius(barW / 3f))
                }
            }
        } else {
            model.series.forEachIndexed { si, ser ->
                val color = LINE_COLORS[si % LINE_COLORS.size]
                val maxPts = (0 until n).mapNotNull { i -> ser.maxC[i]?.let { Triple(i, Offset(x(i), yT(it)), it) } }.let { if (hebrew) it.reversed() else it }
                val minPts = (0 until n).mapNotNull { i -> ser.minC[i]?.let { Offset(x(i), yT(it)) } }.let { if (hebrew) it.reversed() else it }
                fun smooth(pts: List<Offset>) = Path().apply {
                    if (pts.isEmpty()) return@apply
                    moveTo(pts[0].x, pts[0].y)
                    for (k in 1 until pts.size) { val mx = (pts[k - 1].x + pts[k].x) / 2f; cubicTo(mx, pts[k - 1].y, mx, pts[k].y, pts[k].x, pts[k].y) }
                }
                if (maxPts.size >= 2 && minPts.size >= 2) {
                    val maxLine = smooth(maxPts.map { it.second })
                    val minLine = smooth(minPts)
                    // the band between the daily low and high, revealed from the start to the end
                    val band = Path().apply { addPath(maxLine); val rev = minPts.reversed(); lineTo(rev.first().x, rev.first().y); for (k in 1 until rev.size) { val mx = (rev[k - 1].x + rev[k].x) / 2f; cubicTo(mx, rev[k - 1].y, mx, rev[k].y, rev[k].x, rev[k].y) }; close() }
                    val reveal = if (hebrew) Pair(size.width - padR - plotW * p - 2f, size.width) else Pair(0f, padL + plotW * p + 2f)
                    clipRect(left = reveal.first, top = 0f, right = reveal.second, bottom = size.height) {
                        drawPath(band, Brush.verticalGradient(listOf(color.copy(alpha = 0.28f), color.copy(alpha = 0.04f)), startY = top, endY = bottom))
                        drawPath(maxLine, color, style = Stroke(width = 3.dp.toPx()))
                        drawPath(minLine, color.copy(alpha = 0.7f), style = Stroke(width = 1.8.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))))
                    }
                }
                // a dot per day (hollow for the less certain days 6-7), drawn once the line has passed it
                val shown = ((p - 0.15f) / 0.85f).coerceIn(0f, 1f)
                // above every point: the sky icon, then the day's low and high ("16°/24°"); crowded charts stagger the labels and keep icons to three places
                val crowded = model.series.size > 2
                maxPts.forEach { (i, pt, c) ->
                    val order = if (hebrew) n - 1 - i else i
                    if (order / n.toFloat() > shown) return@forEach
                    if (WeekChart.lowConfidence(i)) { drawCircle(color, 4.5.dp.toPx(), pt, style = Stroke(1.8.dp.toPx())) } else drawCircle(color, 4.5.dp.toPx(), pt)
                    val mn = ser.minC[i]
                    paint.color = (if (model.series.size == 1) ink else color).copy(alpha = shown).toArgb(); paint.textSize = (if (crowded) 9.dp else 10.5.dp).toPx()
                    val ly = (pt.y - 9.dp.toPx() - si * 11.dp.toPx()).coerceAtLeast(24.dp.toPx())
                    val text = if (mn != null) TempFormat.short(mn, fahrenheit) + "/" + TempFormat.short(c, fahrenheit) else TempFormat.short(c, fahrenheit)
                    drawIntoCanvas { it.nativeCanvas.drawText(text, pt.x, ly, paint) }
                    if (model.series.size <= 3) {
                        val icon = com.clockweather.core.weather.SkyEmoji.of(ser.sky.getOrNull(i))
                        if (icon.isNotEmpty()) { paint.textSize = 14.dp.toPx(); paint.color = Color.Black.copy(alpha = shown).toArgb(); drawIntoCanvas { it.nativeCanvas.drawText(icon, pt.x, ly - 13.dp.toPx(), paint) } }
                    }
                }
            }
        }
        // the day strip under the plot: weekday letters and what matters that day
        for (i in 0 until n) {
            paint.color = ink.copy(alpha = if (i == selected) 1f else 0.75f).toArgb(); paint.textSize = 11.dp.toPx()
            drawIntoCanvas { it.nativeCanvas.drawText(WeekChart.shortDay(model.dates[i], hebrew), x(i), bottom + 16.dp.toPx(), paint) }
            val icons = buildString {
                if (model.anyMark(i, DayMark.RAIN)) append("🌧")
                if (model.anyMark(i, DayMark.HEAT) || model.anyMark(i, DayMark.EXTREME_HEAT)) append("🔥")
                if (model.anyMark(i, DayMark.COLD)) append("🥶")
            }
            paint.textSize = 12.dp.toPx(); paint.color = ink.copy(alpha = p).toArgb()
            drawIntoCanvas { it.nativeCanvas.drawText(icons, x(i), bottom + 34.dp.toPx(), paint) }
        }
    }
}

/** The week as a table per place: day, sky, low - high, rain chance and amount, strongest wind and UV of the day (from the hourly data when it is there). */
@Composable
private fun WeekTable(model: WeekModel, today: LocalDate, fahrenheit: Boolean, hebrew: Boolean) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        model.series.forEachIndexed { si, ser ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(LINE_COLORS[si % LINE_COLORS.size]))
                        Text(" " + ser.name, style = MaterialTheme.typography.titleSmall)
                    }
                    Row(Modifier.fillMaxWidth()) {
                        listOf(R.string.week_col_day to 2.1f, R.string.week_col_sky to 0.9f, R.string.week_col_temp to 1.9f, R.string.week_col_rain to 1.6f, R.string.week_col_wind to 1.1f, R.string.week_col_uv to 0.8f).forEach { (res, w) ->
                            Text(stringResource(res), Modifier.weight(w), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
                        }
                    }
                    model.dates.indices.forEach { i ->
                        val mx = ser.maxC[i]; val mn = ser.minC[i]
                        val faded = if (WeekChart.lowConfidence(i)) 0.7f else 1f
                        val marks = ser.marks[i].joinToString("") { when (it) { DayMark.RAIN -> "🌧"; DayMark.HEAT -> "🔥"; DayMark.EXTREME_HEAT -> "🔥"; DayMark.COLD -> "🥶" } }
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            val c = MaterialTheme.colorScheme.onSurface.copy(alpha = faded)
                            Text(WeekChart.dayName(model.dates[i], today, hebrew).removePrefix(if (hebrew) "יום " else "") + (if (marks.isNotEmpty()) " $marks" else ""), Modifier.weight(2.1f), style = MaterialTheme.typography.bodySmall, color = c)
                            Text(com.clockweather.core.weather.SkyEmoji.of(ser.sky.getOrNull(i)).ifEmpty { "–" }, Modifier.weight(0.9f), style = MaterialTheme.typography.bodyMedium)
                            Text(if (mx != null && mn != null) TempFormat.short(mn, fahrenheit) + " – " + TempFormat.short(mx, fahrenheit) else "–", Modifier.weight(1.9f), style = MaterialTheme.typography.bodySmall, color = c)
                            Text((ser.rainPct[i]?.let { "$it%" } ?: "–") + (ser.rainMm[i]?.takeIf { it >= 0.1 }?.let { " · " + "%.1f".format(java.util.Locale.ENGLISH, it) } ?: ""), Modifier.weight(1.6f), style = MaterialTheme.typography.bodySmall, color = c)
                            Text(ser.windKmh.getOrNull(i)?.let { "${it.toInt()}" } ?: "–", Modifier.weight(1.1f), style = MaterialTheme.typography.bodySmall, color = c)
                            Text(ser.uvMax.getOrNull(i)?.let { "${it.toInt()}" } ?: "–", Modifier.weight(0.8f), style = MaterialTheme.typography.bodySmall, color = c)
                        }
                    }
                }
            }
        }
        Text(stringResource(R.string.week_table_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
    }
}
