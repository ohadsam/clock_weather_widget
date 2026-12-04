package com.clockweather.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.PowerManager
import android.widget.RemoteViews
import com.clockweather.app.MainActivity
import com.clockweather.app.R
import com.clockweather.app.data.SettingsStore
import com.clockweather.app.data.WeatherWorker
import com.clockweather.app.music.MusicActionReceiver
import com.clockweather.app.music.MusicWatcher
import com.clockweather.core.clock.FlipMath
import com.clockweather.core.music.MusicBanner
import com.clockweather.core.widget.Section
import com.clockweather.core.widget.WidgetLayout
import com.clockweather.core.clock.WorldClock
import com.clockweather.core.widget.ClockStyle
import com.clockweather.core.widget.WidgetKind
import java.time.Instant
import kotlin.concurrent.thread

/**
 * The home-screen widgets. One class per WidgetKind (the launcher lists each in its picker); all share this code.
 * Thin on purpose: ask Snapshot for data, WidgetRenderer for pixels, push the bitmap. Every minute a TICK alarm
 * triggers a short burst of frames (the flip) for clock kinds when the screen is on.
 */
open class ClockWidgetProvider : AppWidgetProvider() {
    protected open val kind: WidgetKind = WidgetKind.CLASSIC

    override fun onEnabled(context: Context) {
        WeatherWorker.schedule(context)
        TickScheduler.scheduleNext(context)
    }

    override fun onDisabled(context: Context) {
        if (allIds(context).isEmpty()) TickScheduler.cancel(context)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        pushAll(context, manager, ids, kind)
        TickScheduler.scheduleNext(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle) {
        pushAll(context, manager, intArrayOf(id), kind)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == TickScheduler.ACTION_TICK) {
            val pending = goAsync()
            thread(name = "clock-tick") { try { tick(context) } finally { pending.finish() } }
            return
        }
        super.onReceive(context, intent)
        if (intent.action in RESCHEDULE_ACTIONS) {
            TickScheduler.scheduleNext(context)
            updateAll(context)
        }
    }

    private fun tick(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        if (allIds(context).isEmpty()) return
        val now = Instant.now()
        val settings = SettingsStore.load(context)
        val zone = java.time.ZoneId.systemDefault()
        val screenOn = (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isInteractive != false
        val before = now.minusSeconds(60).atZone(zone)
        val from = WorldClock.digits(before.hour, before.minute, settings.use24h)
        val flipKinds = if (screenOn && !settings.calmAnimations && settings.clockStyle == ClockStyle.FLIP) setOf(WidgetKind.CLASSIC, WidgetKind.CLOCK) else emptySet()
        for ((k, ids) in idsByKind(context, manager)) if (k !in flipKinds) pushAll(context, manager, ids, k, now)
        if (flipKinds.isNotEmpty()) {
            for (p in FlipMath.burst()) {
                for ((k, ids) in idsByKind(context, manager)) if (k in flipKinds) pushAll(context, manager, ids, k, now, from, p)
                if (p < 1f) Thread.sleep(FlipMath.DURATION_MS / FlipMath.FRAMES.toLong())
            }
        }
        TickScheduler.scheduleNext(context, System.currentTimeMillis())
    }

    companion object {
        private val RESCHEDULE_ACTIONS = setOf(
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_LOCALE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
        )

        /** Every provider class and the kind it shows (keep in sync with AndroidManifest.xml). */
        private val PROVIDERS: List<Pair<Class<out ClockWidgetProvider>, WidgetKind>> = listOf(
            ClockWidgetProvider::class.java to WidgetKind.CLASSIC,
            ClockOnlyWidgetProvider::class.java to WidgetKind.CLOCK,
            WeatherWidgetProvider::class.java to WidgetKind.WEATHER,
            AgendaWidgetProvider::class.java to WidgetKind.AGENDA,
            StripWidgetProvider::class.java to WidgetKind.STRIP,
        )

        private fun idsByKind(context: Context, manager: AppWidgetManager): List<Pair<WidgetKind, IntArray>> =
            PROVIDERS.map { (cls, k) -> k to manager.getAppWidgetIds(ComponentName(context, cls)) }.filter { it.second.isNotEmpty() }

        private fun allIds(context: Context): List<Int> =
            idsByKind(context, AppWidgetManager.getInstance(context)).flatMap { it.second.toList() }

        /** Redraw every placed widget of every kind now (after Settings change or fresh weather data). */
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            for ((k, ids) in idsByKind(context, manager)) pushAll(context, manager, ids, k)
        }

        private fun pushAll(context: Context, manager: AppWidgetManager, ids: IntArray, kind: WidgetKind, now: Instant = Instant.now(), flipFrom: IntArray? = null, progress: Float = 1f) {
            val density = context.resources.displayMetrics.density
            val st = Snapshot.build(context, now, flipFrom, progress, kind)
            for (id in ids) {
                val (wDp, hDp) = sizeDp(manager.getAppWidgetOptions(id), context)
                val bmp = WidgetRenderer.render(context, (wDp * density).toInt(), (hDp * density).toInt(), density, st)
                val rv = RemoteViews(context.packageName, R.layout.widget_clock)
                rv.setImageViewBitmap(R.id.widget_image, bmp)
                rv.setOnClickPendingIntent(R.id.tap_clock, open(context, if (kind == WidgetKind.WEATHER) "weather" else "settings", id * 2))
                rv.setOnClickPendingIntent(R.id.tap_weather, open(context, "weather", id * 2 + 1))
                wireMusic(context, rv, st, wDp, hDp)
                manager.updateAppWidget(id, rv)
            }
        }

        /** Show the banner's tap zones only when the renderer drew the banner (same plan call, same inputs). */
        private fun wireMusic(context: Context, rv: RemoteViews, st: RenderState, wDp: Int, hDp: Int) {
            val lines = MusicBanner.lines(st.music)
            val shown = lines != null && Section.MUSIC_BANNER in WidgetLayout.plan(wDp, hDp, st.settings, st.kind, true)
            val rtl = st.hebrew
            rv.setViewVisibility(R.id.music_row_ltr, if (shown && !rtl) android.view.View.VISIBLE else android.view.View.GONE)
            rv.setViewVisibility(R.id.music_row_rtl, if (shown && rtl) android.view.View.VISIBLE else android.view.View.GONE)
            if (!shown || lines == null) return
            val (open, play, next) = if (rtl) Triple(R.id.music_open_rtl, R.id.music_play_rtl, R.id.music_next_rtl) else Triple(R.id.music_open_ltr, R.id.music_play_ltr, R.id.music_next_ltr)
            val launch = context.packageManager.getLaunchIntentForPackage(MusicBanner.OS_MUSIC_PACKAGE)
            if (launch != null) rv.setOnClickPendingIntent(open, PendingIntent.getActivity(context, 9001, launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            rv.setOnClickPendingIntent(play, musicAction(context, MusicWatcher.ACTION_PLAY_PAUSE, 9002))
            rv.setViewVisibility(next, if (lines.canNext) android.view.View.VISIBLE else android.view.View.GONE)
            if (lines.canNext) rv.setOnClickPendingIntent(next, musicAction(context, MusicWatcher.ACTION_NEXT, 9003))
        }

        private fun musicAction(context: Context, action: String, code: Int): PendingIntent =
            PendingIntent.getBroadcast(context, code, Intent(context, MusicActionReceiver::class.java).setAction(action), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        private fun sizeDp(o: Bundle, context: Context): Pair<Int, Int> {
            val portrait = context.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT
            val w = if (portrait) o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250) else o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 250)
            val h = if (portrait) o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 150) else o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 150)
            return w.coerceIn(60, 800) to h.coerceIn(40, 800)
        }

        private fun open(context: Context, screen: String, code: Int): PendingIntent {
            val i = Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_SCREEN, screen).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            return PendingIntent.getActivity(context, code, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
    }
}

/** Clock-only widget (any clock style). */
class ClockOnlyWidgetProvider : ClockWidgetProvider() { override val kind = WidgetKind.CLOCK }

/** Weather-first widget. */
class WeatherWidgetProvider : ClockWidgetProvider() { override val kind = WidgetKind.WEATHER }

/** Today's events and next alarm. */
class AgendaWidgetProvider : ClockWidgetProvider() { override val kind = WidgetKind.AGENDA }

/** One slim row: time, date, temperature. */
class StripWidgetProvider : ClockWidgetProvider() { override val kind = WidgetKind.STRIP }
