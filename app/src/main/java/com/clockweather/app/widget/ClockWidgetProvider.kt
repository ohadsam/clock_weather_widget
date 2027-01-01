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
import com.clockweather.app.data.HeartbeatWorker
import com.clockweather.app.data.SettingsStore
import com.clockweather.app.data.TickState
import com.clockweather.app.data.DiagLog
import com.clockweather.app.data.StepWorker
import com.clockweather.app.data.WeatherRepository
import com.clockweather.app.data.WeatherWorker
import com.clockweather.app.music.MusicActionReceiver
import com.clockweather.app.music.MusicWatcher
import com.clockweather.core.clock.FlipMath
import com.clockweather.core.music.MusicBanner
import com.clockweather.core.widget.Section
import com.clockweather.core.clock.WorldClock
import com.clockweather.core.weather.WeatherAnim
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
        if (SettingsStore.load(context).showSteps) StepWorker.schedule(context)
        com.clockweather.app.data.CalendarChangeWorker.schedule(context)
        HeartbeatWorker.schedule(context)
        TickScheduler.scheduleNext(context)
    }

    override fun onDisabled(context: Context) {
        if (allIds(context).isEmpty()) TickScheduler.cancel(context)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ScreenWake.ensure(context)
        DiagLog.log(context, "onUpdate ${ids.size} widget(s) (launcher or system asked for a redraw)")
        pushAll(context, manager, ids, kind)
        TickScheduler.scheduleNext(context)
        HeartbeatWorker.schedule(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle) {
        pushAll(context, manager, intArrayOf(id), kind)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == TickScheduler.ACTION_TICK) {
            val pending = goAsync()
            val t0 = System.currentTimeMillis()
            thread(name = "clock-tick") {
                try {
                    DiagLog.log(context, "tick recv late=${(t0 % 60_000L) / 1000.0}s into minute, last-minute-tick=${(t0 - TickState.last(context)) / 1000}s ago, ${DiagLog.state(context)}")
                    tick(context)
                    DiagLog.log(context, "tick done in ${System.currentTimeMillis() - t0} ms")
                } catch (t: Throwable) {
                    DiagLog.error(context, "tick", t)
                } finally { pending.finish() }
            }
            return
        }
        // A new time zone (or a clock change) must be picked up by this long-lived process, or the widget would keep the old zone.
        if (intent.action == Intent.ACTION_TIMEZONE_CHANGED || intent.action == Intent.ACTION_TIME_CHANGED) java.util.TimeZone.setDefault(null)
        if (intent.action in RESCHEDULE_ACTIONS) DiagLog.log(context, "recv ${intent.action?.substringAfterLast('.')}")
        super.onReceive(context, intent)
        if (intent.action in RESCHEDULE_ACTIONS) {
            TickScheduler.scheduleNext(context)
            com.clockweather.app.data.CountdownAlarm.restore(context)
            updateAll(context)
        }
    }

    private fun tick(context: Context) {
        frameCache.set(HashMap())
        // with the system TextClock on, the per-minute redraw only swaps the picture (partial update): the clock view is not rebuilt, so it never blinks or waits;
        // a full update every 10th minute (and every settings change / repair) re-sends everything as a safety net
        partialMode.set((System.currentTimeMillis() / 60_000L) % 10L != 0L)
        try { tickFrames(context) } finally { frameCache.remove(); partialMode.remove() }
    }

    private fun tickFrames(context: Context) {
        ScreenWake.ensure(context)
        // Re-arm FIRST: if anything below throws or the process dies, the chain of minute ticks must survive.
        TickScheduler.scheduleNext(context)
        val manager = AppWidgetManager.getInstance(context)
        if (allIds(context).isEmpty()) return
        val now = Instant.now()
        val rotateSec = TickState.rotating(context)
        if (com.clockweather.core.clock.TickMath.isRotationTick(now.toEpochMilli(), rotateSec, TickState.last(context))) { DiagLog.log(context, "rotation turn (period ${rotateSec}s)"); halfTick(context, manager, now, rotateSec); return }
        DiagLog.log(context, "minute tick draws ${now.atZone(java.time.ZoneId.systemDefault()).toLocalTime().withSecond(0).withNano(0)}")
        // the flip / fade / loop animations only make sense when the widget was showing the previous minute; after missed ticks (screen off, Doze) or a second tick in the
        // same minute the right time is pushed at once, plain, so waking the phone never shows the old time for the length of an animation
        val nowMs = now.toEpochMilli()
        // a tick more than 3 s late means the owner has been looking at the old minute already: no 4 s flip on top of that, show the right time at once
        val onTime = nowMs % 60_000L < 3_000L || com.clockweather.core.widget.Rotation.valid(SettingsStore.load(context).agendaRotateSeconds) < 60 && TickState.rotating(context) > 0
        val showedPreviousMinute = onTime && TickState.last(context) / 60_000L == nowMs / 60_000L - 1
        TickState.mark(context)
        val settings = SettingsStore.load(context)
        val zone = java.time.ZoneId.systemDefault()
        val screenOn = (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isInteractive != false
        // quiet hours (night mode) and "calm animations" both mean: only the plain minute update, no flip / lid / weather loop
        com.clockweather.app.data.HavdalahAlert.check(context, settings, now)
        com.clockweather.app.data.CandleAlert.check(context, settings, now)
        val shabbat = settings.shabbatMode && settings.places.firstOrNull { it.id == settings.activePlaceId }?.let { p ->
            com.clockweather.core.sun.ShabbatMode.isActive(now.atZone(zone).toLocalDate(), now.atZone(zone).toLocalTime(), p.lat, p.lon, zone, settings.inIsrael)
        } == true
        // the system "remove animations" switch (animator scale 0) means: no animation here either
        val reduceMotion = android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        val night = settings.calmAtNight && settings.places.firstOrNull { it.id == settings.activePlaceId }?.let { p ->
            com.clockweather.core.sun.SunTimes.compute(now.atZone(zone).toLocalDate(), p.lat, p.lon, zone)?.let { t -> val lt = now.atZone(zone).toLocalTime(); lt.isAfter(t.sunset) || lt.isBefore(t.sunrise) }
        } == true
        val calm = settings.calmAnimations || shabbat || night || reduceMotion || com.clockweather.core.widget.QuietHours.isQuiet(settings.quietHoursEnabled, settings.quietFromHour, settings.quietToHour, now.atZone(zone).toLocalTime())
        val before = now.minusSeconds(60).atZone(zone)
        val from = WorldClock.digits(before.hour, before.minute, settings.use24h)
        val animate = screenOn && !calm && showedPreviousMinute
        val flipKinds = if (animate) kindsWithStyle(context, manager, settings, ClockStyle.FLIP) else emptySet()
        // banners with several items (events, parked vehicles) take turns every 30 s: the minute tick is one of those turns and fades like the half-minute one
        val rotating = bannersRotate(context, now)
        val period = com.clockweather.core.widget.Rotation.valid(settings.agendaRotateSeconds)
        // a period of 60 s needs no wake-up between minute ticks; shorter ones do
        TickState.setRotating(context, if (rotating && period < 60) period else 0)
        val rotKinds = if (rotating && animate) ROTATING_KINDS else emptySet()
        val old = now.minusSeconds(period.toLong())
        for ((k, ids) in idsByKind(context, manager)) if (k !in flipKinds && k !in rotKinds) pushAll(context, manager, ids, k, now)
        if (flipKinds.isNotEmpty()) {
            val burst = FlipMath.burst()
            // the animation must take FlipMath.DURATION_MS in real time, however slow a frame is: the owner's log showed 8 frames taking ~3.8 s on a busy launcher, so
            // the new minute appeared seconds late. Frames whose time has already passed are skipped; the last frame (the new minute) is always pushed
            val t0 = System.currentTimeMillis()
            val step = FlipMath.DURATION_MS / FlipMath.FRAMES.toLong()
            var skipped = 0
            for ((i, p) in burst.withIndex()) {
                if (i < burst.size - 1 && System.currentTimeMillis() - t0 > (i + 1) * step) { skipped++; continue }
                // the banner fades out over the first half of the flip and the next item fades in over the second half
                val half = i < burst.size / 2
                val fade = (if (half) 1f - (i + 1f) / (burst.size / 2f + 1f) else (i - burst.size / 2 + 1f) / (burst.size - burst.size / 2 + 0f)).coerceIn(0f, 1f)
                for ((k, ids) in idsByKind(context, manager)) if (k in flipKinds) {
                    if (k in rotKinds) pushAll(context, manager, ids, k, now, from, p, fade = fade, bannerNow = if (half) old else null) else pushAll(context, manager, ids, k, now, from, p)
                }
                if (p < 1f) { val wait = (i + 1) * step - (System.currentTimeMillis() - t0); if (wait > 0) Thread.sleep(wait) }
            }
            DiagLog.log(context, "flip burst took ${System.currentTimeMillis() - t0} ms, $skipped of ${burst.size} frames skipped")
        }
        playBannerFade(context, manager, rotKinds - flipKinds, now, period)
        playLidOpening(context, manager, settings, animate, now)
        playWeatherLoop(context, manager, settings, animate, now)
    }

    /** The mid-minute tick: only the rotating banners change (the clock minute did not), fading from one item to the next. */
    private fun halfTick(context: Context, manager: AppWidgetManager, now: Instant, period: Int) {
        if (period <= 0) return
        val settings = SettingsStore.load(context)
        val screenOn = (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isInteractive != false
        if (!screenOn) return
        val reduceMotion = android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        if (settings.calmAnimations || reduceMotion) { for ((k, ids) in idsByKind(context, manager)) if (k in ROTATING_KINDS) pushAll(context, manager, ids, k, now); return }
        playBannerFade(context, manager, ROTATING_KINDS, now, period)
    }

    /** True when the events or parked vehicles banner has more than one item, so it needs the half-minute turn. */
    private fun bannersRotate(context: Context, now: Instant): Boolean {
        val st = Snapshot.build(context, now)
        val events = if (st.settings.showAgenda) com.clockweather.core.agenda.Agenda.forToday(st.agenda, st.now, st.zone, st.settings.agendaIncludeAllDay, st.settings.agendaHideAfterMin).size else 0
        return com.clockweather.core.widget.Rotation.rotates(events) || (st.settings.showParkingRow && com.clockweather.core.widget.Rotation.rotates(st.parked.size))
    }

    /** Fade the old banner item out and the new one in (3 frames each, about half a second) on the given kinds; the last frame is the normal picture. */
    private fun playBannerFade(context: Context, manager: AppWidgetManager, kinds: Set<WidgetKind>, now: Instant, period: Int) {
        if (kinds.isEmpty()) return
        val targets = idsByKind(context, manager).filter { it.first in kinds }
        if (targets.isEmpty()) return
        val steps = 3
        val old = now.minusSeconds(period.toLong())
        for (f in 0 until 2 * steps) {
            val fade = com.clockweather.core.widget.Rotation.fadeAlpha(f, steps)
            for ((k, ids) in targets) pushAll(context, manager, ids, k, now, fade = fade, bannerNow = if (f < steps) old else null)
            Thread.sleep(90L)
        }
    }

    /** Clock kinds that have at least one placed widget whose effective clock style (global + its own override) is [style]. */
    private fun kindsWithStyle(context: Context, manager: AppWidgetManager, settings: com.clockweather.core.widget.WidgetSettings, style: ClockStyle): Set<WidgetKind> =
        idsByKind(context, manager).filter { (k, ids) -> (k == WidgetKind.CLASSIC || k == WidgetKind.CLOCK || k == WidgetKind.TILE_CLOCK || k == WidgetKind.WIDE_CLOCK_WEATHER) && ids.any { settings.forWidget(it).clockStyle == style } }.map { it.first }.toSet()

    /** On the hour the pocket watch lid opens (1 s). Only for clock kinds with the pocket style, screen on, animations not calmed. */
    private fun playLidOpening(context: Context, manager: AppWidgetManager, settings: com.clockweather.core.widget.WidgetSettings, screenOn: Boolean, now: Instant) {
        if (!screenOn || settings.calmAnimations) return
        if (now.atZone(java.time.ZoneId.systemDefault()).minute != 0) return
        val pocketKinds = kindsWithStyle(context, manager, settings, ClockStyle.POCKET) + (if (settings.goldenClock) kindsWithStyle(context, manager, settings, ClockStyle.DIGITAL) else emptySet())
        val targets = idsByKind(context, manager).filter { it.first in pocketKinds }
        if (targets.isEmpty()) return
        val steps = 12
        for (i in 0..steps) {
            val t = i / steps.toFloat(); val eased = (1f - Math.cos(Math.PI * t).toFloat()) / 2f
            for ((k, ids) in targets) pushAll(context, manager, ids, k, now, lidOpen = eased)
            Thread.sleep(80L)
        }
    }

    /** One 1.5 s loop of the animated weather illustration, only for kinds that show weather and skies that have a loop. */
    private fun playWeatherLoop(context: Context, manager: AppWidgetManager, settings: com.clockweather.core.widget.WidgetSettings, screenOn: Boolean, now: Instant) {
        if (!screenOn || settings.calmAnimations || !settings.animateWeather || !settings.showWeather) return
        val f = settings.activePlaceId?.let { WeatherRepository.cached(context, it) } ?: return
        val sky = f.current?.sky ?: f.today(now)?.sky ?: return
        if (!WeatherAnim.has(WeatherAnim.key(sky, f.current?.isDay ?: true))) return
        val weatherKinds = setOf(WidgetKind.CLASSIC, WidgetKind.WEATHER, WidgetKind.STRIP, WidgetKind.TILE_WEATHER, WidgetKind.WIDE_CLOCK_WEATHER)
        val targets = idsByKind(context, manager).filter { it.first in weatherKinds }
        if (targets.isEmpty()) return
        for (i in 0 until WeatherAnim.FRAMES) {
            for ((k, ids) in targets) pushAll(context, manager, ids, k, now, animMs = i * 1000L / WeatherAnim.FPS)
            Thread.sleep(1000L / WeatherAnim.FPS)
        }
        for ((k, ids) in targets) pushAll(context, manager, ids, k, now) // back to the still
    }

    companion object {
        /** Kinds that can show the rotating events / vehicles banners. */
        private val ROTATING_KINDS = setOf(WidgetKind.CLASSIC, WidgetKind.AGENDA, WidgetKind.TILE_NEXT)

        private val RESCHEDULE_ACTIONS = setOf(
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_LOCALE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            android.app.AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
        )

        /** Every provider class and the kind it shows (keep in sync with AndroidManifest.xml). */
        private val PROVIDERS: List<Pair<Class<out ClockWidgetProvider>, WidgetKind>> = listOf(
            ClockWidgetProvider::class.java to WidgetKind.CLASSIC,
            ClockOnlyWidgetProvider::class.java to WidgetKind.CLOCK,
            WeatherWidgetProvider::class.java to WidgetKind.WEATHER,
            AgendaWidgetProvider::class.java to WidgetKind.AGENDA,
            StripWidgetProvider::class.java to WidgetKind.STRIP,
            TileClockWidgetProvider::class.java to WidgetKind.TILE_CLOCK,
            TileWeatherWidgetProvider::class.java to WidgetKind.TILE_WEATHER,
            TileDateWidgetProvider::class.java to WidgetKind.TILE_DATE,
            TileNextWidgetProvider::class.java to WidgetKind.TILE_NEXT,
            TileSunWidgetProvider::class.java to WidgetKind.TILE_SUN,
            WideClockWeatherWidgetProvider::class.java to WidgetKind.WIDE_CLOCK_WEATHER,
        )

        private fun idsByKind(context: Context, manager: AppWidgetManager): List<Pair<WidgetKind, IntArray>> =
            PROVIDERS.map { (cls, k) -> k to manager.getAppWidgetIds(ComponentName(context, cls)) }.filter { it.second.isNotEmpty() }

        fun hasWidgets(context: Context): Boolean = allIds(context).isNotEmpty()

        /** Every placed widget as (appWidgetId, kind), for the "Widgets on my home screen" settings. */
        fun placed(context: Context): List<Pair<Int, WidgetKind>> =
            idsByKind(context, AppWidgetManager.getInstance(context)).flatMap { (k, ids) -> ids.map { it to k } }.sortedBy { it.first }

        private fun allIds(context: Context): List<Int> =
            idsByKind(context, AppWidgetManager.getInstance(context)).flatMap { it.second.toList() }

        /** Re-arm the minute tick and redraw. With [onlyIfStale] the redraw happens only when the last tick is over 2 minutes old. */
        fun repair(context: Context, onlyIfStale: Boolean = false, staleMs: Long = 2 * 60_000L, wrongMinuteOnly: Boolean = false) {
            TickScheduler.scheduleNext(context)
            val nowMs = System.currentTimeMillis()
            val age = (nowMs - TickState.last(context)) / 1000
            // wake-ups (screen on): what matters is whether the widget shows THIS minute, not how many seconds ago it was drawn - the minute alarm of a sleeping phone
            // runs 7-20 s late, so a draw 56 s ago is already the wrong minute
            if (wrongMinuteOnly) {
                val shown = TickState.last(context) / 60_000L; val current = nowMs / 60_000L
                if (shown == current) { DiagLog.log(context, "repair skipped: widget already shows this minute (drawn ${age}s ago)"); return }
                DiagLog.log(context, "repair redraws at once: widget shows minute -${current - shown} (drawn ${age}s ago)")
                TickState.mark(context)
                partialMode.set(true)
                try { updateAll(context) } finally { partialMode.remove() }
                DiagLog.log(context, "repair drew in ${System.currentTimeMillis() - nowMs} ms")
                return
            }
            if (onlyIfStale && age * 1000 < staleMs) { DiagLog.log(context, "repair skipped: last minute tick ${age}s ago is fresh"); return }
            DiagLog.log(context, "repair redraws (last minute tick ${age}s ago, onlyIfStale=$onlyIfStale)")
            TickState.mark(context)
            updateAll(context)
        }

        /** Redraw every placed widget of every kind now (after Settings change or fresh weather data). */
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            for ((k, ids) in idsByKind(context, manager)) pushAll(context, manager, ids, k)
            com.clockweather.app.data.WearSync.push(context)
        }

        /** While one tick plays its frames: the data snapshot per (kind, own-settings widget) built for the first frame (thread of that tick only). */
        /** True while a tick or a screen-on repair pushes: with the system TextClock only the picture is replaced (see [tick]). */
        private val partialMode = ThreadLocal<Boolean?>()
        private val frameCache = ThreadLocal<MutableMap<Pair<WidgetKind, Int?>, RenderState>?>()

        private fun pushAll(context: Context, manager: AppWidgetManager, ids: IntArray, kind: WidgetKind, now: Instant = Instant.now(), flipFrom: IntArray? = null, progress: Float = 1f, animMs: Long = -1L, lidOpen: Float = 1f, fade: Float = 1f, bannerNow: Instant? = null) {
            val density = context.resources.displayMetrics.density
            val global = SettingsStore.load(context)
            val cache = frameCache.get()
            val shared by lazy { Snapshot.build(context, now, flipFrom, progress, kind, animMs, lidOpen, fade = fade, bannerNow = bannerNow) }
            for (id in ids) try {
                // a widget the owner customised gets its own snapshot; all others share one
                val own = global.perWidget.containsKey(id.toString())
                // the frames of one animation burst reuse the first frame's data (calendar, alarm, steps, music ... cost ~0.5 s per build, which made the 8-frame flip
                // take 4 s, so the new minute appeared seconds late); only the animation fields change per frame
                val st = if (cache != null) cache.getOrPut(kind to (if (own) id else null)) { val t1 = System.currentTimeMillis(); Snapshot.build(context, now, kind = kind, widgetId = if (own) id else null).also { DiagLog.log(context, "data snapshot $kind built in ${System.currentTimeMillis() - t1} ms") } }
                    .copy(flipFrom = flipFrom, flipProgress = progress, animMs = animMs, lidOpen = lidOpen, fade = fade, bannerNow = bannerNow)
                else if (own) Snapshot.build(context, now, flipFrom, progress, kind, animMs, lidOpen, widgetId = id, fade = fade, bannerNow = bannerNow) else shared
                val (wDp, hDp) = sizeDp(manager.getAppWidgetOptions(id), context)
                // optional system TextClock for the time (the launcher updates it itself, exactly on the minute); the picture then leaves the time out
                val shaped = st.kind.shape(st.settings)
                val face = com.clockweather.core.widget.NativeClock.face(shaped)
                val plan = com.clockweather.core.widget.WidgetLayout.plan(wDp, hDp, st.settings, kind)
                val box = if (face != null) com.clockweather.core.widget.NativeClock.box(plan, shaped) else null
                val tR = System.currentTimeMillis()
                val bmp = WidgetRenderer.render(context, (wDp * density).toInt(), (hDp * density).toInt(), density, if (face != null && box != null) st.copy(nativeTime = true) else st)
                val renderMs = System.currentTimeMillis() - tR
                val rv = RemoteViews(context.packageName, R.layout.widget_clock)
                rv.setImageViewBitmap(R.id.widget_image, bmp)
                rv.setContentDescription(R.id.widget_image, Speech.describe(st))
                val partial = partialMode.get() == true && face != null && box != null
                if (!partial) setNativeClock(rv, face, box, shaped, wDp, hDp, density)
                val intents = HashMap<com.clockweather.core.widget.TapTarget, PendingIntent?>()
                com.clockweather.core.widget.TapZones.rows(plan).forEachIndexed { i, target ->
                    rv.setOnClickPendingIntent(ROW_IDS[i], intents.getOrPut(target) { WidgetTaps.pending(context, target, st.settings, id) })
                }
                rv.setViewVisibility(R.id.tap_settings, if (st.settings.showSettingsButton) android.view.View.VISIBLE else android.view.View.GONE)
                rv.setOnClickPendingIntent(R.id.tap_settings, open(context, "settings", id * 16 + 15))
                val roomy = wDp >= 150 && hDp >= 90
                val nightBtn = com.clockweather.core.widget.BedsideButtons.night(st.settings.bedsideButtons)
                val deskBtn = com.clockweather.core.widget.BedsideButtons.desk(st.settings.bedsideButtons)
                // first slot (next to the gear): night when shown, else desk; second slot: desk, only when both are shown
                rv.setViewVisibility(R.id.tap_bedside, if (roomy && (nightBtn || deskBtn)) android.view.View.VISIBLE else android.view.View.GONE)
                rv.setOnClickPendingIntent(R.id.tap_bedside, if (nightBtn) open(context, "bedside", 900_000 + id) else open(context, "desk", 910_000 + id))
                rv.setContentDescription(R.id.tap_bedside, context.getString(if (nightBtn) R.string.open_bedside else R.string.open_desk))
                rv.setViewVisibility(R.id.tap_desk, if (roomy && nightBtn && deskBtn) android.view.View.VISIBLE else android.view.View.GONE)
                rv.setOnClickPendingIntent(R.id.tap_desk, open(context, "desk", 910_000 + id))
                wireMusic(context, rv, st, plan)
                val tU = System.currentTimeMillis()
                if (partial) manager.partiallyUpdateAppWidget(id, rv) else manager.updateAppWidget(id, rv)
                // where the time goes (only for plain redraws, not for animation frames): drawing the picture, handing it to the launcher, and its size
                if (cache == null || flipFrom == null && animMs < 0 && fade >= 1f) DiagLog.log(context, "pushed widget $id $kind: render ${renderMs} ms, send ${System.currentTimeMillis() - tU} ms, picture ${bmp.width}x${bmp.height} (${bmp.byteCount / 1024} KB), ${if (partial) "partial" else "full"}${if (face != null) ", system clock" else ""}")
            } catch (t: Throwable) {
                // one widget failing to draw must not stop the others, and the reason must be visible in Settings -> Widget status
                DiagLog.error(context, "push widget $id ($kind)", t)
            }
        }

        /** Show (or hide) the system TextClock over the clock area: right face, colour like the picture clock's digits, 12 / 24 h as chosen, box set by padding. */
        private fun setNativeClock(rv: RemoteViews, face: com.clockweather.core.widget.NativeClock.Face?, box: com.clockweather.core.widget.NativeClock.Box?, s: com.clockweather.core.widget.WidgetSettings, wDp: Int, hDp: Int, density: Float) {
            val ids = mapOf(
                com.clockweather.core.widget.NativeClock.Face.THIN to R.id.native_clock_thin, com.clockweather.core.widget.NativeClock.Face.BLACK to R.id.native_clock_black,
                com.clockweather.core.widget.NativeClock.Face.MONO to R.id.native_clock_mono, com.clockweather.core.widget.NativeClock.Face.LIGHT to R.id.native_clock_light,
            )
            if (face == null || box == null) { rv.setViewVisibility(R.id.native_clock_box, android.view.View.GONE); return }
            val pal = com.clockweather.core.widget.Palettes.byId(s.paletteId) ?: com.clockweather.core.widget.Palettes.DEFAULT
            fun ch(a: Int, b: Int, shift: Int) = (((a shr shift) and 0xFF) * 0.45f + ((b shr shift) and 0xFF) * 0.55f).toInt().coerceIn(0, 255)
            val color = (0xFF shl 24) or (ch(pal.accent, pal.panelText, 16) shl 16) or (ch(pal.accent, pal.panelText, 8) shl 8) or ch(pal.accent, pal.panelText, 0)
            val pattern = com.clockweather.core.widget.NativeClock.pattern(s.use24h)
            rv.setViewVisibility(R.id.native_clock_box, android.view.View.VISIBLE)
            val top = (box.topDp * density).toInt(); val bottom = ((hDp - box.topDp - box.heightDp).coerceAtLeast(0f) * density).toInt(); val side = (4 * density).toInt()
            rv.setViewPadding(R.id.native_clock_box, side, top, side, bottom)
            for ((f, id) in ids) {
                rv.setViewVisibility(id, if (f == face) android.view.View.VISIBLE else android.view.View.GONE)
                if (f == face) {
                    rv.setTextColor(id, color)
                    rv.setCharSequence(id, "setFormat12Hour", pattern)
                    rv.setCharSequence(id, "setFormat24Hour", pattern)
                }
            }
        }

        private val ROW_IDS = intArrayOf(
            R.id.tap_r0, R.id.tap_r1, R.id.tap_r2, R.id.tap_r3, R.id.tap_r4, R.id.tap_r5, R.id.tap_r6, R.id.tap_r7, R.id.tap_r8, R.id.tap_r9,
            R.id.tap_r10, R.id.tap_r11, R.id.tap_r12, R.id.tap_r13, R.id.tap_r14, R.id.tap_r15, R.id.tap_r16, R.id.tap_r17, R.id.tap_r18, R.id.tap_r19,
        )

        /** Show the banner's tap zones only when the renderer drew the banner (same plan call, same inputs). */
        private fun wireMusic(context: Context, rv: RemoteViews, st: RenderState, plan: com.clockweather.core.widget.LayoutPlan) {
            val lines = MusicBanner.lines(st.music)
            val shown = lines != null && Section.MUSIC_BANNER in plan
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

        /** Which widget type a placed widget is (read from its provider), for the add-widget wizard. */
        fun kindOf(context: Context, id: Int): WidgetKind {
            val cn = AppWidgetManager.getInstance(context).getAppWidgetInfo(id)?.provider?.className
            return PROVIDERS.firstOrNull { it.first.name == cn }?.second ?: WidgetKind.CLASSIC
        }

        /** Current size of one placed widget in dp (for the "too small" suggestion in settings). */
        fun sizeOf(context: Context, id: Int): Pair<Int, Int> = sizeDp(AppWidgetManager.getInstance(context).getAppWidgetOptions(id), context)

        private fun sizeDp(o: Bundle, context: Context): Pair<Int, Int> {
            val portrait = context.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT
            val w = if (portrait) o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250) else o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 250)
            val h = if (portrait) o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 150) else o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 150)
            return w.coerceIn(60, 800) to h.coerceIn(40, 800)
        }

        internal fun open(context: Context, screen: String, code: Int): PendingIntent {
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

/** Small clock widget. */
class TileClockWidgetProvider : ClockWidgetProvider() { override val kind = WidgetKind.TILE_CLOCK }

/** Small weather widget. */
class TileWeatherWidgetProvider : ClockWidgetProvider() { override val kind = WidgetKind.TILE_WEATHER }

/** Hebrew date widget. */
class TileDateWidgetProvider : ClockWidgetProvider() { override val kind = WidgetKind.TILE_DATE }

/** Alarm and event widget. */
class TileNextWidgetProvider : ClockWidgetProvider() { override val kind = WidgetKind.TILE_NEXT }

/** Sun and Shabbat widget. */
class TileSunWidgetProvider : ClockWidgetProvider() { override val kind = WidgetKind.TILE_SUN }

/** Clock and weather widget. */
class WideClockWeatherWidgetProvider : ClockWidgetProvider() { override val kind = WidgetKind.WIDE_CLOCK_WEATHER }
