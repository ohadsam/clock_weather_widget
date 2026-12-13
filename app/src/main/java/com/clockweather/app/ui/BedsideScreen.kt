package com.clockweather.app.ui

import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clockweather.app.R
import com.clockweather.app.data.AlarmSource
import com.clockweather.app.widget.Snapshot
import com.clockweather.core.alarm.AlarmIndicator
import com.clockweather.core.hebrew.HebrewDateFormat
import com.clockweather.core.weather.SkyEmoji
import com.clockweather.core.weather.TempFormat
import com.clockweather.core.widget.BedsideItem
import com.clockweather.core.widget.BedsideLayout
import com.clockweather.core.widget.BedsideLook
import com.clockweather.core.widget.BedsideLooks
import com.clockweather.core.widget.WidgetSettings
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * Bedside / desk screen: the phone stays awake showing the time, and the lines the owner chose (temperature, date, Hebrew date, alarm,
 * sunrise and sunset). Night mode shows settings.bedsideLook (dim, on black, lowest brightness); desk mode shows settings.deskLook (a
 * brighter, coloured look). Both keep the screen on and hide the system bars while open; the brightness and bars are restored on leaving.
 * Tap anywhere to leave.
 */
@Composable
fun BedsideScreen(settings: WidgetSettings, nightMode: Boolean, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val look = remember(nightMode, settings.bedsideLook, settings.deskLook) { BedsideLooks.forMode(nightMode, settings.bedsideLook, settings.deskLook) }
    val items = remember(settings.bedsideItems) { BedsideItem.parse(settings.bedsideItems) }
    val hebrew = Snapshot.isHebrew(ctx, settings.language)
    val activity = ctx as? ComponentActivity
    DisposableEffect(look.id, nightMode) {
        val window = activity?.window
        val before = window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        fun setBrightness(v: Float) { window?.let { w -> val lp = w.attributes; lp.screenBrightness = v; w.attributes = lp } }
        val bars = window?.let { androidx.core.view.WindowCompat.getInsetsController(it, it.decorView) }
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setBrightness(look.bright)
        bars?.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars?.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        onDispose {
            bars?.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            setBrightness(before)
        }
    }
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) { while (true) { delay(1000); now = Instant.now() } }
    // weather and sun times change slowly: read the saved forecast once a minute, not every second
    val minute = now.epochSecond / 60
    val st = remember(minute) { Snapshot.build(ctx, now) }
    val zone = ZoneId.systemDefault()
    val local = now.atZone(zone)
    val loc = if (hebrew) Locale("he") else Locale.ENGLISH
    val alarm = if (BedsideItem.ALARM in items) AlarmSource.next(ctx, settings.ignoredAlarmPackages)?.takeIf { AlarmIndicator.visible(it, now, 0, settings.alarmPackage) } else null
    val timeText = DateTimeFormatter.ofPattern(if (settings.use24h) "HH:mm" else "h:mm", Locale.ENGLISH).format(local)
    val ink = Color(look.ink); val accent = Color(look.accent)

    val lines = buildList {
        if (BedsideItem.TEMP in items) st.forecast?.current?.let { add(SkyEmoji.of(it.sky) + " " + TempFormat.short(it.tempC, settings.fahrenheit)) }
        val today = st.forecast?.today(now)
        if (BedsideItem.HILO in items && today != null) add("↑ " + TempFormat.short(today.maxC, settings.fahrenheit) + "   ↓ " + TempFormat.short(today.minC, settings.fahrenheit))
        if (BedsideItem.DATE in items) add(DateTimeFormatter.ofPattern(if (hebrew) "EEEE, d בMMMM" else "EEEE, d MMMM", loc).format(local))
        if (BedsideItem.HEBREW in items) {
            val hd = HebrewDateFormat.hebrewDateAt(local.toLocalDate(), local.toLocalTime(), today?.sunset?.toLocalTime(), settings.rollHebrewAtSunset)
            add(HebrewDateFormat.full(hd, hebrew, withYear = false))
        }
        if (BedsideItem.SUN in items && today != null) {
            val f = DateTimeFormatter.ofPattern(if (settings.use24h) "HH:mm" else "h:mm", Locale.ENGLISH)
            val sr = today.sunrise; val ss = today.sunset
            if (sr != null && ss != null) add("☀↑ " + f.format(sr) + "   ☀↓ " + f.format(ss))
        }
        if (alarm != null) add("⏰ " + AlarmIndicator.label(alarm, now, zone, settings.use24h, hebrew))
    }
    // sizes: the tallest line is the temperature, so it gets the biggest type after the time
    @Composable fun Lines(align: Alignment.Horizontal, size: Int) {
        Column(horizontalAlignment = align, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            lines.forEachIndexed { i, t -> Text(t, color = if (i == 0) ink else ink.copy(alpha = 0.85f), fontSize = if (i == 0) (size + 8).sp else size.sp, fontWeight = if (i == 0) FontWeight.Medium else FontWeight.Normal, textAlign = TextAlign.Center) }
        }
    }

    androidx.compose.foundation.layout.BoxWithConstraints(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(look.top), Color(look.bottom)))).clickable(onClickLabel = stringResource(R.string.bedside_exit)) { onBack() },
        contentAlignment = Alignment.Center,
    ) {
        val w = maxWidth.value
        val narrow = BedsideLooks.narrow(w)
        val chars = timeText.length.toFloat()
        when (look.layout) {
            BedsideLayout.BIG -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(timeText, color = ink, fontSize = BedsideLooks.fitSp(w - 32f, chars, 130f).sp, fontWeight = FontWeight.Light, textAlign = TextAlign.Center, maxLines = 1, softWrap = false)
                Lines(Alignment.CenterHorizontally, 22)
            }
            BedsideLayout.SPLIT -> if (narrow) Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(timeText, color = ink, fontSize = BedsideLooks.fitSp(w - 48f, chars, 110f).sp, fontWeight = FontWeight.Light, maxLines = 1, softWrap = false)
                Box(Modifier.size(width = 120.dp, height = 3.dp).clip(RoundedCornerShape(2.dp)).background(accent))
                Lines(Alignment.CenterHorizontally, 20)
            } else Row(Modifier.padding(24.dp), horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(timeText, color = ink, fontSize = 110.sp, fontWeight = FontWeight.Light, maxLines = 1, softWrap = false)
                Box(Modifier.size(width = 3.dp, height = 140.dp).clip(RoundedCornerShape(2.dp)).background(accent))
                Lines(Alignment.Start, 20)
            }
            BedsideLayout.CARDS -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
                val parts = timeText.split(":")
                // two cards of digits plus padding and the colon must fit the width (they overflowed and wrapped on a phone upright)
                val fs = BedsideLooks.fitSp(w - 56f, chars + 3f, 100f)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    for ((i, p) in parts.withIndex()) {
                        if (i > 0) Text(":", color = accent, fontSize = (fs * 0.72f).sp)
                        Box(Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xFF0E1218)).padding(horizontal = (fs * 0.2f).dp, vertical = (fs * 0.1f).dp), contentAlignment = Alignment.Center) {
                            Text(p, color = ink, fontSize = fs.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.SansSerif, maxLines = 1, softWrap = false)
                        }
                    }
                }
                Lines(Alignment.CenterHorizontally, 22)
            }
            BedsideLayout.ANALOG -> if (narrow) Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                AnalogDial(local.hour % 12 + local.minute / 60f, local.minute + local.second / 60f, ink, accent, Modifier.size(minOf(260f, w - 64f).dp))
                Text(timeText, color = ink, fontSize = 48.sp, fontWeight = FontWeight.Light, maxLines = 1, softWrap = false)
                Lines(Alignment.CenterHorizontally, 18)
            } else Row(Modifier.padding(24.dp), horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
                AnalogDial(local.hour % 12 + local.minute / 60f, local.minute + local.second / 60f, ink, accent, Modifier.size(230.dp))
                Column(horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(timeText, color = ink, fontSize = 48.sp, fontWeight = FontWeight.Light, maxLines = 1, softWrap = false)
                    Lines(Alignment.Start, 18)
                }
            }
        }
    }
}

/** A plain dial with hour and minute hands, drawn in the look's colours (no art, so it stays sharp at any size). */
@Composable
private fun AnalogDial(hour: Float, minute: Float, ink: Color, accent: Color, modifier: Modifier) {
    Canvas(modifier) {
        val c = Offset(size.width / 2f, size.height / 2f); val r = size.minDimension / 2f * 0.95f
        drawCircle(ink.copy(alpha = 0.12f), r)
        drawCircle(ink, r, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()))
        for (i in 0 until 12) {
            val a = Math.toRadians(i * 30.0 - 90.0); val big = i % 3 == 0
            val r1 = r * (if (big) 0.80f else 0.88f)
            drawLine(ink, Offset(c.x + cos(a).toFloat() * r1, c.y + sin(a).toFloat() * r1), Offset(c.x + cos(a).toFloat() * r * 0.96f, c.y + sin(a).toFloat() * r * 0.96f), strokeWidth = (if (big) 4 else 2).dp.toPx(), cap = StrokeCap.Round)
        }
        fun hand(len: Float, deg: Float, w: Float, color: Color) {
            val a = Math.toRadians(deg - 90.0)
            drawLine(color, c, Offset(c.x + cos(a).toFloat() * len, c.y + sin(a).toFloat() * len), strokeWidth = w, cap = StrokeCap.Round)
        }
        hand(r * 0.5f, hour * 30f, 7.dp.toPx(), ink)
        hand(r * 0.78f, minute * 6f, 4.dp.toPx(), ink)
        drawCircle(accent, 6.dp.toPx(), c)
    }
}
