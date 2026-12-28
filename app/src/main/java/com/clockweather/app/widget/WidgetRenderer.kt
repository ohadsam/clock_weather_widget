package com.clockweather.app.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.clockweather.core.agenda.Agenda
import com.clockweather.core.alarm.AlarmIndicator
import com.clockweather.core.clock.ClockZone
import com.clockweather.core.clock.FlipMath
import com.clockweather.core.clock.Freshness
import com.clockweather.core.clock.WorldClock
import com.clockweather.core.hebrew.HebrewDateFormat
import com.clockweather.core.hebrew.HolidayBadge
import com.clockweather.core.hebrew.Holidays
import com.clockweather.core.music.MusicBanner
import com.clockweather.core.sun.SunTimes
import com.clockweather.core.widget.PocketMetal
import com.clockweather.core.sun.Zmanim
import com.clockweather.core.weather.TempFormat
import com.clockweather.core.weather.WeatherOutlook
import com.clockweather.core.weather.WeatherWords
import com.clockweather.core.widget.ClockStyle
import com.clockweather.core.widget.Palette
import com.clockweather.core.widget.Palettes
import com.clockweather.core.widget.PocketWatchGeometry
import com.clockweather.core.widget.Section
import com.clockweather.core.widget.WidgetLayout
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * Draws one frame of the widget into a Bitmap (transparent canvas). The home-screen widget and the in-app preview both
 * call this, which is what keeps them identical (parity rule). Decisions about WHAT to show come from :core
 * (WidgetLayout, Agenda, AlarmIndicator, Holidays); this class only paints. It must not read settings or data itself.
 */
object WidgetRenderer {
    private const val MAX_PIXELS = 1_600_000
    /** Width of one banner button's tap zone; widget_clock.xml uses the same 40 dp. */
    private const val MUSIC_BUTTON_DP = 40f

    fun render(ctx: Context, widthPx: Int, heightPx: Int, density: Float, st: RenderState): Bitmap {
        var w = widthPx.coerceAtLeast(2); var h = heightPx.coerceAtLeast(2); var d = density
        val px = w.toLong() * h
        if (px > MAX_PIXELS) { val k = Math.sqrt(MAX_PIXELS.toDouble() / px).toFloat(); w = (w * k).toInt(); h = (h * k).toInt(); d *= k }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Painter(ctx, Canvas(bmp), d, st, w / d, h / d).paintAll()
        return bmp
    }

    private class Painter(val ctx: Context, val c: Canvas, val d: Float, val st: RenderState, val wDp: Float, val hDp: Float) {
        val s = st.kind.shape(st.settings)
        val pal: Palette = Palettes.byId(s.paletteId) ?: Palettes.DEFAULT
        val rtl = st.hebrew
        val local = st.now.atZone(st.zone)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val use24 = s.use24h
        val ink = pal.panelText
        /** The owner's own flip-card colour (wins over palette, seasonal and night looks). */
        val cardPick = com.clockweather.core.widget.CardColors.byId(s.cardColor)
        val cardTopC = cardPick?.top ?: pal.cardTop
        val cardBottomC = cardPick?.bottom ?: pal.cardBottom
        val cardDigitC = cardPick?.digit ?: pal.digit
        /** Text that sits straight on the wallpaper (not inside a panel): the owner's colour choice (global, or per line), and the plate that goes behind it. */
        fun colorId(element: String) = s.elementColors[element] ?: s.textColor
        fun looseInk(element: String): Int = when (colorId(element)) { "light" -> 0xFFFFFFFF.toInt(); "dark" -> 0xFF14181F.toInt(); "gold" -> 0xFFFFD36B.toInt(); "sky" -> 0xFF8EC9FF.toInt(); "mint" -> 0xFF9BE8B5.toInt(); "rose" -> 0xFFFFA8C5.toInt(); else -> pal.panelText }
        fun plateColor(element: String): Int = when (colorId(element)) { "light", "gold", "sky", "mint", "rose" -> 0xFF000000.toInt(); "dark" -> 0xFFFFFFFF.toInt(); else -> pal.panel }
        /** The owner's font family for those lines (null = the default one). */
        fun textTypeface(bold: Boolean): Typeface? = com.clockweather.core.widget.NumberFont.byId(s.textFont).family?.let { Typeface.create(it, if (bold) Typeface.BOLD else Typeface.NORMAL) }

        fun dp(v: Float) = v * d

        fun paintAll() {
            val plan = WidgetLayout.plan(wDp.toInt(), hDp.toInt(), st.settings, st.kind)
            if (s.backgroundAlphaPct > 0) {
                p.style = Paint.Style.FILL; p.color = withAlpha(pal.panel, s.backgroundAlphaPct)
                com.clockweather.core.widget.BackgroundGradients.byId(s.backgroundGradient)?.let { g ->
                    p.shader = LinearGradient(0f, 0f, c.width.toFloat(), c.height.toFloat(), withAlpha(g.from, s.backgroundAlphaPct), withAlpha(g.to, s.backgroundAlphaPct), Shader.TileMode.CLAMP)
                }
                c.drawRoundRect(RectF(0f, 0f, c.width.toFloat(), c.height.toFloat()), dp(s.cornerRadiusDp.toFloat()), dp(s.cornerRadiusDp.toFloat()), p)
                p.shader = null
            }
            var y = 0f
            for (sec in plan.sections) {
                val hh = if (sec == plan.flex) plan.clockHeightDp.toFloat() else WidgetLayout.costDp(sec).toFloat()
                val r = RectF(dp(4f), dp(y), dp(wDp - 4f), dp(y + hh))
                when (sec) {
                    Section.CLOCK -> drawClock(r)
                    Section.DATE_LINE -> drawDateLine(r)
                    Section.WEATHER_PANEL -> drawWeatherPanel(r)
                    Section.ALARM_CHIP -> drawAlarm(r)
                    Section.TIMERS -> drawTimers(r)
                    Section.AGENDA_BANNER -> drawAgenda(r)
                    Section.WORLD_CLOCKS -> drawWorld(r)
                    Section.FOOTER -> drawFooter(r)
                    Section.MUSIC_BANNER -> drawMusic(r)
                    Section.STRIP -> drawStrip(r)
                    Section.HOURLY -> drawHourly(r)
                    Section.TIMES -> drawTimes(r)
                    Section.PARKING -> drawParking(r)
                }
                y += hh
            }
            if (s.showSettingsButton && wDp >= 150f && hDp >= 90f) drawGear()
            if (wDp >= 150f && hDp >= 90f) {
                val night = com.clockweather.core.widget.BedsideButtons.night(s.bedsideButtons)
                val desk = com.clockweather.core.widget.BedsideButtons.desk(s.bedsideButtons)
                if (night) drawBedsideGlyph("\u263E", 0)
                if (desk) drawBedsideGlyph("\u263C", if (night) 1 else 0)
            }
            if (s.seasonalTheme && wDp >= 150f && hDp >= 90f) drawOrnament()
        }

        /** On a holiday (festive looks on) a small painted ornament sits in the top corner opposite the gear. */
        fun drawOrnament() {
            val day = com.clockweather.core.widget.Season.effectiveDay(local.toLocalDate(), local.toLocalTime(), st.forecast?.today(st.now)?.sunset?.toLocalTime())
            val holidayKey = com.clockweather.core.widget.Season.ornamentKey(day, s.inIsrael)
            // no holiday: Shabbat candles (Friday afternoon to Saturday sunset), else the picture of the Hebrew month
            val key = holidayKey ?: com.clockweather.core.widget.MonthOrnaments.key(local.toLocalDate(), local.toLocalTime(), st.forecast?.today(st.now)?.sunset?.toLocalTime())
            // Hanukkah has one picture per day (orn_hanukkah_1..8); until they exist the general one is used
            val bmp = ArtCache.get(ctx, "orn_$key") ?: ArtCache.get(ctx, "orn_" + (com.clockweather.core.widget.Season.of(day, s.inIsrael)?.ornament ?: return)) ?: return
            val side = dp(30f)
            val left = if (rtl) c.width - side - dp(6f) else dp(6f)
            c.drawBitmap(bmp, null, RectF(left, dp(4f), left + side, dp(4f) + side), Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true })
        }

        /** A small, quiet gear in the top corner (the matching tap zone opens Settings). */
        /** A small round moon button next to the gear: tapping it opens the desk / night screen (the tap zone is a view over this spot). */
        /** Small round button glyph in the top corner: slot 0 is next to the gear, slot 1 one button further. */
        fun drawBedsideGlyph(glyph: String, slot: Int) {
            val off = 38f + 34f * slot
            val cxm = if (rtl) dp(off) else c.width - dp(off)
            val cym = dp(12f)
            p.reset(); p.isAntiAlias = true
            p.color = withAlpha(ink, 28); c.drawCircle(cxm, cym, dp(11f), p)
            p.color = withAlpha(ink, 90); p.textSize = dp(13f); p.textAlign = Paint.Align.CENTER
            val fm = p.fontMetrics
            c.drawText(glyph, cxm, cym - (fm.ascent + fm.descent) / 2f, p)
        }

        fun drawGear() {
            p.reset(); p.isAntiAlias = true
            p.color = withAlpha(ink, 55); p.textSize = dp(14f); p.textAlign = if (rtl) Paint.Align.LEFT else Paint.Align.RIGHT
            c.drawText("\u2699", if (rtl) dp(8f) else c.width - dp(8f), dp(17f), p)
        }

        // ---------- number font (clock digits and temperatures) ----------
        val numberFont = com.clockweather.core.widget.NumberFont.byId(s.numberFont)
        fun numberTypeface(default: Typeface): Typeface = numberFont.family?.let { Typeface.create(it, if (numberFont.bold) Typeface.BOLD else Typeface.NORMAL) } ?: default

        // ---------- clock ----------
        fun digits() = WorldClock.digits(local.hour, local.minute, use24)

        fun drawClock(r: RectF) {
            if (st.nativeTime && com.clockweather.core.widget.NativeClock.face(s) != null) return // the system TextClock sits here
            when (s.clockStyle) {
                ClockStyle.FLIP -> drawFlip(r)
                ClockStyle.DIGITAL -> {
                    val tf = digitalTypeface()
                    if (s.digitalStyle == "stacked" && !s.goldenClock) drawStackedDigital(r, tf)
                    else if (s.digitalStyle == "pill" && !s.goldenClock) {
                        val pill = RectF(r.left + r.width() * 0.04f, r.top + r.height() * 0.1f, r.right - r.width() * 0.04f, r.bottom - r.height() * 0.1f)
                        p.reset(); p.isAntiAlias = true; p.color = withAlpha(pal.cardTop, 200); p.setShadowLayer(dp(4f), 0f, dp(2f), 0x44000000)
                        c.drawRoundRect(pill, pill.height() / 2f, pill.height() / 2f, p); p.clearShadowLayer()
                        drawBigText(RectF(pill.left + pill.height() * 0.3f, pill.top + pill.height() * 0.08f, pill.right - pill.height() * 0.3f, pill.bottom - pill.height() * 0.08f), timeText(), tf)
                    }
                    else if (!(s.goldenClock && r.width() >= r.height() * 1.05f)) drawBigText(r, timeText(), tf)
                    else {
                        // a small decorative gold pocket watch (open, lid animates on the hour) beside the big digital time, at the end side
                        val side = minOf(r.height() * 0.34f, r.width() * 0.16f).coerceAtLeast(dp(28f))
                        val watch = if (rtl) RectF(r.left, r.centerY() - side / 2f, r.left + side, r.centerY() + side / 2f) else RectF(r.right - side, r.centerY() - side / 2f, r.right, r.centerY() + side / 2f)
                        val time = if (rtl) RectF(watch.right, r.top, r.right, r.bottom) else RectF(r.left, r.top, watch.left, r.bottom)
                        drawBigText(time, timeText(), tf)
                        drawPocketWatch(watch)
                    }
                }
                ClockStyle.MINIMAL -> drawBigText(RectF(r.left, r.top, r.right, r.top + r.height() * 0.7f), timeText(), numberTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL)))
                ClockStyle.ANALOG -> drawAnalog(r)
                ClockStyle.POCKET -> drawPocketWatch(r)
            }
        }

        fun timeText(): String {
            val dg = digits()
            val hh = if (use24) "${dg[0]}${dg[1]}" else "${dg[0] * 10 + dg[1]}"
            return "$hh:${dg[2]}${dg[3]}"
        }

        /** Typeface of the digital clock for the chosen [WidgetSettings.digitalStyle] (an explicit number font still wins). */
        fun digitalTypeface(): Typeface = when (s.digitalStyle) {
            "bold" -> numberTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL))
            "mono" -> numberTypeface(Typeface.create("monospace", Typeface.BOLD))
            "pill" -> numberTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL))
            else -> numberTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL))
        }

        /** Hours over minutes, two big lines (needs a tall area; falls back to one line in a wide, short one). */
        fun drawStackedDigital(r: RectF, tf: Typeface) {
            val d = digits()
            if (r.height() < r.width() * 0.5f) { drawBigText(r, timeText(), tf); return }
            val half = r.height() / 2f
            drawBigText(RectF(r.left, r.top, r.right, r.top + half), (if (!use24 && d[0] == 0) "${d[1]}" else "${d[0]}${d[1]}"), tf)
            drawBigText(RectF(r.left, r.top + half, r.right, r.bottom), "${d[2]}${d[3]}", tf)
        }

        fun drawBigText(r: RectF, text: String, tf: Typeface) {
            p.reset(); p.isAntiAlias = true; p.typeface = tf; p.color = ink
            p.setShadowLayer(dp(3f), 0f, dp(1.5f), 0x66000000)
            p.textAlign = Paint.Align.CENTER
            var size = r.height() * 0.82f
            p.textSize = size
            val maxW = r.width() * 0.96f
            if (p.measureText(text) > maxW) { size *= maxW / p.measureText(text); p.textSize = size }
            val fm = p.fontMetrics
            // the palette colours the digits too: a vertical fade from its accent to its light text colour (so every look is visible on a bare wallpaper)
            p.shader = LinearGradient(0f, r.top, 0f, r.bottom, mix(pal.accent, pal.panelText, 0.25f), mix(pal.accent, pal.panelText, 0.8f), Shader.TileMode.CLAMP)
            c.drawText(text, r.centerX(), r.centerY() - (fm.ascent + fm.descent) / 2f, p)
            p.shader = null
        }

        fun drawFlip(r: RectF) {
            val (cwDp, chDp) = WidgetLayout.cardSizeDp((r.width() / d).toInt(), (r.height() / d).toInt(), s.scalePct)
            val cw = dp(cwDp.toFloat()); val ch = dp(chDp.toFloat()).coerceAtMost(r.height())
            val gap = dp(8f)
            val left = r.centerX() - (cw * 2 + gap) / 2f
            val top = r.centerY() - ch / 2f
            val now = digits()
            val from = st.flipFrom
            val pairs = listOf(0 to 1, 2 to 3)
            pairs.forEachIndexed { i, (a, b) ->
                // thin sheets peek out above and below the front card, as in the original HTC clock: pale, slightly narrower, hairline thin
                val layer = dp(2f)
                val box = RectF(left + i * (cw + gap), top + 2f * layer, left + i * (cw + gap) + cw, top + ch - layer)
                val rad = box.width() * 0.12f
                for (k in 2 downTo 1) {
                    val inset = k * layer * 1.6f
                    val tone = mix(cardTopC, 0xFF000000.toInt(), if (k == 2) 0.16f else 0.08f)
                    p.reset(); p.isAntiAlias = true; p.color = tone
                    c.drawRoundRect(RectF(box.left + inset, box.top - k * layer, box.right - inset, box.centerY()), rad, rad, p)
                    if (k == 1) c.drawRoundRect(RectF(box.left + inset, box.centerY(), box.right - inset, box.bottom + layer), rad, rad, p)
                }
                val newText = if (use24 || i == 1) "${now[a]}${now[b]}" else "${now[a] * 10 + now[b]}".padStart(2, ' ').trim()
                val animate = from != null && st.flipProgress < 1f && (from[a] != now[a] || from[b] != now[b])
                if (!animate) { drawHalf(box, newText, top = true, scale = 1f); drawHalf(box, newText, top = false, scale = 1f); drawHinge(box) }
                else {
                    val oldText = if (use24 || i == 1) "${from!![a]}${from[b]}" else "${from!![a] * 10 + from[b]}"
                    // static halves: new top, old bottom; moving halves: old top folding down, new bottom unfolding
                    drawHalf(box, newText, top = true, scale = 1f)
                    drawHalf(box, oldText, top = false, scale = 1f)
                    val pr = st.flipProgress
                    val fold = FlipMath.oldTopScale(pr); val unfold = FlipMath.newBottomScale(pr)
                    if (fold > 0f) drawHalf(box, oldText, top = true, scale = fold, shade = 1f - fold)
                    if (unfold > 0f) drawHalf(box, newText, top = false, scale = unfold, shade = 1f - unfold)
                    drawHinge(box)
                }
            }
            if (!use24 && s.showAmPm) {
                p.reset(); p.isAntiAlias = true; p.color = ink; p.textSize = dp(11f); p.textAlign = Paint.Align.LEFT; p.setShadowLayer(dp(2f), 0f, dp(1f), 0x66000000)
                c.drawText(if (local.hour < 12) "AM" else "PM", left + dp(6f), top + ch - dp(6f), p)
            }
        }

        fun drawHalf(box: RectF, text: String, top: Boolean, scale: Float, shade: Float = 0f) {
            if (scale <= 0f) return
            val cy = box.centerY()
            c.save()
            c.scale(1f, scale, box.centerX(), cy)
            val clip = if (top) RectF(box.left, box.top, box.right, cy) else RectF(box.left, cy, box.right, box.bottom)
            c.clipRect(clip)
            val rad = box.width() * 0.12f
            p.reset(); p.isAntiAlias = true
            p.setShadowLayer(dp(4f), 0f, dp(2f), 0x55000000)
            p.color = if (top) cardTopC else cardBottomC
            c.drawRoundRect(box, rad, rad, p)
            p.clearShadowLayer()
            p.shader = if (top) LinearGradient(0f, box.top, 0f, cy, withAlpha(0xFFFFFFFF.toInt(), 18), 0x00FFFFFF, Shader.TileMode.CLAMP)
            else LinearGradient(0f, cy, 0f, box.bottom, 0x00000000, withAlpha(0xFF000000.toInt(), 12), Shader.TileMode.CLAMP)
            c.drawRoundRect(box, rad, rad, p)
            p.shader = null
            p.typeface = numberTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL))
            p.color = cardDigitC; p.textAlign = Paint.Align.CENTER
            p.textSize = box.height() * 0.74f
            while (p.measureText(text) > box.width() * 0.9f && p.textSize > dp(8f)) p.textSize *= 0.95f
            val fm = p.fontMetrics
            c.drawText(text, box.centerX(), cy - (fm.ascent + fm.descent) / 2f, p)
            if (shade > 0f) { p.color = withAlpha(0xFF000000.toInt(), (shade * 45).toInt()); c.drawRect(clip, p) }
            c.restore()
        }

        fun drawHinge(box: RectF) {
            p.reset(); p.isAntiAlias = true; p.color = pal.hinge; p.strokeWidth = dp(1.5f)
            c.drawLine(box.left, box.centerY(), box.right, box.centerY(), p)
        }

        var dialInk = pal.digit

        fun drawAnalog(r: RectF) {
            val rad = (minOf(r.width(), r.height()) / 2f) * 0.92f * (s.scalePct.coerceIn(50, 150) / 100f).coerceAtMost(1.08f)
            val cx = r.centerX(); val cy = r.centerY()
            val art = com.clockweather.core.widget.DialArt.byId(s.dialArt)
            val artBmp = if (art == com.clockweather.core.widget.DialArt.NONE) null else ArtCache.get(ctx, "dial_" + art.id)
            dialInk = if (artBmp != null) (if (art.dark) 0xFFF4F1EA.toInt() else 0xFF2B2B2B.toInt()) else pal.digit
            p.reset(); p.isAntiAlias = true; p.color = withAlpha(pal.cardTop, 92); p.setShadowLayer(dp(5f), 0f, dp(2f), 0x55000000)
            if (artBmp == null) c.drawCircle(cx, cy, rad, p)
            else {
                p.color = 0xFF000000.toInt(); p.setShadowLayer(dp(5f), 0f, dp(2f), 0x55000000); c.drawCircle(cx, cy, rad - dp(0.5f), p); p.clearShadowLayer()
                p.reset(); p.isAntiAlias = true; p.isFilterBitmap = true
                c.drawBitmap(artBmp, null, RectF(cx - rad, cy - rad, cx + rad, cy + rad), p)
            }
            p.clearShadowLayer()
            // the daylight arc (sunrise -> sunset) just inside the rim; the dial shows at a glance how much of the day is left
            val today = st.forecast?.today(st.now)
            com.clockweather.core.widget.SunArc.of(today?.sunrise?.toLocalTime(), today?.sunset?.toLocalTime())?.let { arc ->
                val ar = rad * 0.985f
                p.style = Paint.Style.STROKE; p.strokeWidth = dp(2.2f); p.strokeCap = Paint.Cap.ROUND; p.color = withAlpha(pal.accent, 170)
                c.drawArc(RectF(cx - ar, cy - ar, cx + ar, cy + ar), arc.startDeg - 90f, arc.sweepDeg, false, p)
                p.style = Paint.Style.FILL
            }
            p.color = dialInk; p.strokeCap = Paint.Cap.ROUND
            drawDial(cx, cy, rad)
            val min = local.minute + local.second / 60f
            val hr = (local.hour % 12) + min / 60f
            drawHands(cx, cy, rad, hr * 30f, min * 6f)
            p.color = pal.accent; c.drawCircle(cx, cy, dp(4.5f), p)
        }

        /** Dial marks for the chosen [WidgetSettings.analogFace]. */
        fun drawDial(cx: Float, cy: Float, rad: Float) {
            val face = com.clockweather.core.widget.AnalogFace.byId(s.analogFace)
            p.color = dialInk; p.style = Paint.Style.FILL
            for (i in 0 until 12) {
                val a = Math.toRadians(i * 30.0 - 90.0); val big = i % 3 == 0
                val ca = cos(a).toFloat(); val sa = sin(a).toFloat()
                when (face) {
                    com.clockweather.core.widget.AnalogFace.MODERN -> {
                        if (big) { p.strokeWidth = dp(3f); c.drawLine(cx + ca * rad * 0.84f, cy + sa * rad * 0.84f, cx + ca * rad * 0.94f, cy + sa * rad * 0.94f, p) }
                    }
                    com.clockweather.core.widget.AnalogFace.MINIMAL -> if (big) { p.strokeWidth = dp(2.6f); c.drawLine(cx + ca * rad * 0.78f, cy + sa * rad * 0.78f, cx + ca * rad * 0.95f, cy + sa * rad * 0.95f, p) }
                    com.clockweather.core.widget.AnalogFace.DOTS -> c.drawCircle(cx + ca * rad * 0.88f, cy + sa * rad * 0.88f, dp(if (big) 3.2f else 1.8f), p)
                    com.clockweather.core.widget.AnalogFace.BAR -> { p.strokeWidth = dp(if (big) 4.5f else 2.2f); c.drawLine(cx + ca * rad * (if (big) 0.74f else 0.84f), cy + sa * rad * (if (big) 0.74f else 0.84f), cx + ca * rad * 0.95f, cy + sa * rad * 0.95f, p) }
                    com.clockweather.core.widget.AnalogFace.NUMBERS, com.clockweather.core.widget.AnalogFace.ROMAN -> {
                        val n = if (i == 0) 12 else i
                        val label = if (face == com.clockweather.core.widget.AnalogFace.ROMAN) com.clockweather.core.widget.DialNumerals.roman(n) else "$n"
                        p.reset(); p.isAntiAlias = true; p.color = dialInk; p.textAlign = Paint.Align.CENTER
                        p.typeface = if (face == com.clockweather.core.widget.AnalogFace.ROMAN) Typeface.create("serif", Typeface.BOLD) else Typeface.create("sans-serif-medium", Typeface.NORMAL)
                        p.textSize = rad * (if (face == com.clockweather.core.widget.AnalogFace.ROMAN) 0.17f else 0.2f)
                        val fm = p.fontMetrics
                        c.drawText(label, cx + ca * rad * 0.76f, cy + sa * rad * 0.76f - (fm.ascent + fm.descent) / 2f, p)
                        p.reset(); p.isAntiAlias = true; p.color = dialInk; p.strokeCap = Paint.Cap.ROUND
                    }
                    else -> {
                        p.strokeWidth = dp(if (big) 2.4f else 1.2f)
                        val r1 = rad * (if (big) 0.8f else 0.88f); val r2 = rad * 0.95f
                        c.drawLine(cx + ca * r1, cy + sa * r1, cx + ca * r2, cy + sa * r2, p)
                    }
                }
            }
        }

        /** Hour and minute hand for the chosen [WidgetSettings.analogHands]. */
        fun drawHands(cx: Float, cy: Float, rad: Float, hourDeg: Float, minDeg: Float) {
            when (com.clockweather.core.widget.AnalogHands.byId(s.analogHands)) {
                com.clockweather.core.widget.AnalogHands.ROUND -> { hand(cx, cy, rad * 0.5f, hourDeg, dp(4.5f)); hand(cx, cy, rad * 0.78f, minDeg, dp(3f)) }
                com.clockweather.core.widget.AnalogHands.SLIM -> { hand(cx, cy, rad * 0.5f, hourDeg, dp(2.4f)); hand(cx, cy, rad * 0.8f, minDeg, dp(1.6f)) }
                com.clockweather.core.widget.AnalogHands.BOLD -> { hand(cx, cy, rad * 0.46f, hourDeg, dp(7f)); hand(cx, cy, rad * 0.74f, minDeg, dp(5f)) }
                com.clockweather.core.widget.AnalogHands.SWORD -> { sword(cx, cy, rad * 0.52f, hourDeg, dp(7f)); sword(cx, cy, rad * 0.82f, minDeg, dp(5.5f)) }
            }
        }

        /** A tapered blade: wide near the centre, a point at the tip, and a short tail behind the pivot. */
        fun sword(cx: Float, cy: Float, len: Float, deg: Float, width: Float) {
            val a = Math.toRadians(deg - 90.0); val ca = cos(a).toFloat(); val sa = sin(a).toFloat()
            val nx = -sa; val ny = ca
            val path = android.graphics.Path()
            path.moveTo(cx - ca * len * 0.14f, cy - sa * len * 0.14f)
            path.lineTo(cx + nx * width / 2f + ca * len * 0.12f, cy + ny * width / 2f + sa * len * 0.12f)
            path.lineTo(cx + ca * len, cy + sa * len)
            path.lineTo(cx - nx * width / 2f + ca * len * 0.12f, cy - ny * width / 2f + sa * len * 0.12f)
            path.close()
            p.color = dialInk; p.style = Paint.Style.FILL; c.drawPath(path, p)
        }

        fun hand(cx: Float, cy: Float, len: Float, deg: Float, width: Float, color: Int = dialInk) {
            val a = Math.toRadians(deg - 90.0)
            p.color = color; p.strokeWidth = width; p.strokeCap = Paint.Cap.ROUND
            c.drawLine(cx, cy, cx + cos(a).toFloat() * len, cy + sin(a).toFloat() * len, p)
        }

        /** Dial variant per palette: dark palettes get the black dial, cool/green the ivory one, the rest cream. */
        fun dialName(): String = when (pal.id) { "graphite", "midnight" -> "black"; "ocean", "forest", "classic_white" -> "ivory"; else -> "cream" }

        /**
         * The golden pocket watch from the approved painted art (pw_case = closed hunter case, pw_open_<dial> = open face on the SAME
         * canvas, hands are separate images rotated here). Geometry fractions come from the generated PocketWatchGeometry.
         * The lid opens on the hinge by squashing the lower part of pw_case towards the hinge line (lidOpen 0 -> 1).
         */
        fun drawPocketWatch(r: RectF, forceOpen: Boolean = false) {
            val lid = if (forceOpen) 1f else st.lidOpen
            val metal = PocketMetal.byId(s.pocketMetal).suffix
            val face = ArtCache.get(ctx, "pw_open_" + dialName() + metal) ?: ArtCache.get(ctx, "pw_open_" + dialName())
            val case = ArtCache.get(ctx, "pw_case" + metal) ?: ArtCache.get(ctx, "pw_case")
            if (face == null || case == null) { drawPocketPlaceholder(r); return }
            val g = PocketWatchGeometry
            var h = r.height(); var w = h * g.ASPECT
            if (w > r.width()) { w = r.width(); h = w / g.ASPECT }
            val dst = RectF(r.centerX() - w / 2f, r.centerY() - h / 2f, r.centerX() + w / 2f, r.centerY() + h / 2f)
            p.reset(); p.isAntiAlias = true; p.isFilterBitmap = true
            val hingeY = dst.top + g.HINGE_Y * h
            // open face (without crown/bow) + live hands
            c.drawBitmap(face, null, dst, p)
            val dcx = dst.left + g.DIAL_CX * w; val dcy = dst.top + g.DIAL_CY * h; val dr = g.DIAL_R * w
            val minute = local.minute + local.second / 60f
            val hour = (local.hour % 12) + minute / 60f
            if (lid >= 0.5f) {
                drawHand("pw_hand_hour", g.HOUR_PIVOT_X, g.HOUR_PIVOT_Y, dcx, dcy, hour * 30f, dr * 0.58f)
                drawHand("pw_hand_minute", g.MINUTE_PIVOT_X, g.MINUTE_PIVOT_Y, dcx, dcy, minute * 6f, dr * 0.86f)
            }
            // crown + bow ring (the part of the case above the hinge) always stay
            c.save(); c.clipRect(dst.left, dst.top, dst.right, hingeY); c.drawBitmap(case, null, dst, p); c.restore()
            // the chain (round 8 art, optional): hangs from the bow ring at the top centre of the canvas, drawn only when the asset exists
            ArtCache.get(ctx, "chain_" + PocketMetal.byId(s.pocketMetal).id)?.let { chain ->
                val cw = w * 0.5f; val chH = cw * chain.height / chain.width
                val ringX = dst.centerX(); val ringY = dst.top + 0.04f * h
                // the chain art's ring centre (measured by make-art-assets.py chains) sits on the bow ring of the watch
                val cdst = RectF(ringX - 0.1955f * cw, ringY - 0.1914f * chH, ringX - 0.1955f * cw + cw, ringY - 0.1914f * chH + chH)
                c.save(); c.clipRect(r); c.drawBitmap(chain, null, cdst, p); c.restore()
            }
            // the lid: lower part of the case squashed towards the hinge
            val open = lid.coerceIn(0f, 1f)
            val squash = Math.cos(open * Math.PI / 2.0).toFloat() // 1 closed -> 0 open
            if (squash > 0.02f) {
                c.save(); c.clipRect(dst.left, hingeY, dst.right, dst.bottom)
                c.translate(0f, hingeY); c.scale(1f, squash); c.translate(0f, -hingeY)
                c.drawBitmap(case, null, dst, p)
                c.restore()
            }
        }

        fun drawHand(name: String, pivotX: Float, pivotY: Float, cx: Float, cy: Float, deg: Float, lengthPx: Float) {
            val bmp = ArtCache.get(ctx, name) ?: return
            val sc = lengthPx / (pivotY * bmp.height)
            p.reset(); p.isAntiAlias = true; p.isFilterBitmap = true
            p.setShadowLayer(dp(1.5f), dp(0.5f), dp(1f), 0x55000000)
            c.save(); c.translate(cx, cy); c.rotate(deg); c.scale(sc, sc)
            c.drawBitmap(bmp, -pivotX * bmp.width, -pivotY * bmp.height, p)
            c.restore()
        }

        /** Used only if the art is missing from the build: a plain gold disc watch. */
        fun drawPocketPlaceholder(r: RectF) {
            val gold = 0xFFE0A800.toInt(); val cream = 0xFFFFF4D6.toInt(); val brown = 0xFF3B2F1E.toInt()
            val rad = minOf(r.width(), r.height()) / 2f * 0.92f
            val cx = r.centerX(); val cy = r.centerY()
            p.reset(); p.isAntiAlias = true; p.color = gold; c.drawCircle(cx, cy, rad, p)
            p.color = cream; c.drawCircle(cx, cy, rad * 0.88f, p)
            val min = local.minute + local.second / 60f
            val hr = (local.hour % 12) + min / 60f
            hand(cx, cy, rad * 0.45f, hr * 30f, dp(4f), brown); hand(cx, cy, rad * 0.68f, min * 6f, dp(2.6f), brown)
        }

        // ---------- text helpers ----------
        fun fitText(text: String, box: RectF, color: Int, sizeDp: Float, bold: Boolean = false, align: Paint.Align = Paint.Align.CENTER, shadow: Boolean = true, tf: Typeface? = null) {
            p.reset(); p.isAntiAlias = true; p.color = color
            p.typeface = tf ?: Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL)
            p.textSize = dp(sizeDp)
            if (shadow) p.setShadowLayer(dp(2f), 0f, dp(1f), 0x66000000)
            while (p.measureText(text) > box.width() && p.textSize > dp(8f)) p.textSize *= 0.94f
            var t = text
            if (p.measureText(t) > box.width()) { while (t.length > 1 && p.measureText("$t…") > box.width()) t = t.dropLast(1); t = "$t…" }
            p.textAlign = align
            val fm = p.fontMetrics
            val x = when (align) { Paint.Align.LEFT -> box.left; Paint.Align.RIGHT -> box.right; else -> box.centerX() }
            c.drawText(t, x, box.centerY() - (fm.ascent + fm.descent) / 2f, p)
        }

        /** A text line on the wallpaper: chosen colour, plus (if asked) a soft rounded plate behind just the text so it reads on any wallpaper. */
        fun loose(element: String, text: String, box: RectF, baseSizeDp: Float, bold: Boolean = false, align: Paint.Align = Paint.Align.CENTER) {
            if (text.isEmpty()) return
            // the owner's size choice, but never taller than the row it sits in
            val sizeDp = (baseSizeDp * s.textScalePct / 100f).coerceAtMost(maxOf(baseSizeDp, box.height() / d / 1.5f))
            if (s.textPlatePct > 0) {
                p.reset(); p.isAntiAlias = true
                p.typeface = textTypeface(bold) ?: Typeface.create("sans-serif", if (bold) Typeface.BOLD else Typeface.NORMAL); p.textSize = dp(sizeDp)
                val w = (p.measureText(text) + dp(22f)).coerceAtMost(box.width())
                val h = minOf(box.height(), dp(sizeDp) * 2f)
                val left = when (align) { Paint.Align.LEFT -> box.left; Paint.Align.RIGHT -> box.right - w; else -> box.centerX() - w / 2f }
                val plate = RectF(left, box.centerY() - h / 2f, left + w, box.centerY() + h / 2f)
                p.color = withAlpha(plateColor(element), s.textPlatePct)
                c.drawRoundRect(plate, h / 2f, h / 2f, p)
            }
            fitText(text, box, looseInk(element), sizeDp, bold, align, shadow = colorId(element) != "dark" && s.textPlatePct == 0, tf = textTypeface(bold))
        }

        fun startAlign() = if (rtl) Paint.Align.RIGHT else Paint.Align.LEFT
        fun endAlign() = if (rtl) Paint.Align.LEFT else Paint.Align.RIGHT

        fun pill(r: RectF, alphaPct: Int = s.panelAlphaPct) {
            p.reset(); p.isAntiAlias = true; p.color = withAlpha(pal.panel, alphaPct)
            // panels carry a soft diagonal tint of the palette accent
            p.shader = LinearGradient(r.left, r.top, r.right, r.bottom, withAlpha(pal.panel, alphaPct), withAlpha(mix(pal.panel, pal.accent, 0.35f), alphaPct), Shader.TileMode.CLAMP)
            c.drawRoundRect(r, r.height() / 2f, r.height() / 2f, p)
            p.shader = null
        }

        // ---------- sections ----------
        fun drawDateLine(r: RectF) {
            val loc = if (st.hebrew) Locale("he") else Locale.ENGLISH
            val parts = ArrayList<String>()
            if (s.showGregorianDate) parts += DateTimeFormatter.ofPattern(if (st.hebrew) "EEEE, d בMMMM" else "EEE, d MMM", loc).format(local)
            val sunset = st.forecast?.today(st.now)?.sunset?.toLocalTime()
            val hd = HebrewDateFormat.hebrewDateAt(local.toLocalDate(), local.toLocalTime(), sunset, s.rollHebrewAtSunset)
            if (s.showHebrewDate) parts += HebrewDateFormat.full(hd, st.hebrew, withYear = false)
            if (s.showOmer) com.clockweather.core.hebrew.Omer.day(hd)?.let { parts += com.clockweather.core.hebrew.Omer.text(it, st.hebrew) }
            if (s.showParsha && st.hebrew && (local.dayOfWeek == java.time.DayOfWeek.FRIDAY || local.dayOfWeek == java.time.DayOfWeek.SATURDAY))
                com.clockweather.core.hebrew.WeeklyPortion.label(local.toLocalDate(), s.inIsrael)?.let { parts += "פרשת $it" }
            val box = RectF(r.left, r.top, r.right, r.bottom)
            val todays = if (s.showHolidays) Holidays.headline(local.toLocalDate(), s.inIsrael) else emptyList()
            val holiday = todays.firstOrNull()
            // no special day today: a quiet hint about the next one (Rosh Chodesh, a fast, a holiday) when it is close
            val next = if (holiday == null && s.showJewishEvents) com.clockweather.core.hebrew.JewishEvents.upcoming(local.toLocalDate(), s.inIsrael, s.jewishEventsDays, 1).firstOrNull() else null
            val line = (parts + todays.map { it.name(st.hebrew) } + listOfNotNull(next?.let { com.clockweather.core.hebrew.JewishEvents.line(it, st.hebrew) })).joinToString("  ·  ")
            val badge = todays.firstNotNullOfOrNull { h -> HolidayBadge.drawableKey(h.id)?.let { ArtCache.get(ctx, "hol_$it") } }
            if (badge == null) { loose("date", line, box, 12f); return }
            // the holiday badge sits at the start of the line; the text fits in the remaining width
            val side = minOf(box.height(), dp(22f)); val gap = dp(6f)
            val textW = p.also { it.reset(); it.textSize = dp(12f) }.measureText(line).coerceAtMost(box.width() - side - gap)
            val total = side + gap + textW
            val left = box.centerX() - total / 2f
            val badgeRect = if (rtl) RectF(left + total - side, box.centerY() - side / 2f, left + total, box.centerY() + side / 2f)
            else RectF(left, box.centerY() - side / 2f, left + side, box.centerY() + side / 2f)
            p.reset(); p.isAntiAlias = true; p.isFilterBitmap = true
            c.drawBitmap(badge, null, badgeRect, p)
            val textBox = if (rtl) RectF(left, box.top, left + total - side - gap, box.bottom) else RectF(left + side + gap, box.top, left + total, box.bottom)
            loose("date", line, textBox, 12f, align = startAlign())
        }

        /** Two or three saved places side by side: name, small illustration, temperature, high/low (and a short tomorrow line). */
        fun drawWeatherCells(box: RectF) {
            val primaryName = s.places.firstOrNull { it.id == s.activePlaceId }?.name ?: ""
            val cells = listOf(PlaceWeather(primaryName, st.forecast)) + st.extraWeather
            val cw = box.width() / cells.size
            val numTf = numberTypeface(Typeface.create("sans-serif", Typeface.BOLD))
            cells.forEachIndexed { i, cell ->
                val cb = RectF(box.left + i * cw, box.top, box.left + (i + 1) * cw, box.bottom)
                if (i > 0) { p.reset(); p.color = withAlpha(pal.panelText, 30); c.drawRect(cb.left, box.top + dp(8f), cb.left + dp(1f), box.bottom - dp(8f), p) }
                val inner = RectF(cb.left + dp(5f), cb.top + dp(3f), cb.right - dp(5f), cb.bottom - dp(3f))
                val day = cell.forecast?.today(st.now)
                val rowH = inner.height() / (if (s.showTomorrow) 4f else 3f)
                fitText(cell.name, RectF(inner.left, inner.top, inner.right, inner.top + rowH), pal.panelText, 12f, bold = true, shadow = false)
                if (day == null) { fitText("–", RectF(inner.left, inner.top + rowH, inner.right, inner.bottom), pal.panelText, 18f, shadow = false); return@forEachIndexed }
                val cur = cell.forecast?.current
                val mid = RectF(inner.left, inner.top + rowH, inner.right, inner.top + rowH * 2.1f)
                val icon = minOf(mid.height(), mid.width() * 0.42f)
                val iconBox = if (rtl) RectF(mid.right - icon, mid.centerY() - icon / 2f, mid.right, mid.centerY() + icon / 2f) else RectF(mid.left, mid.centerY() - icon / 2f, mid.left + icon, mid.centerY() + icon / 2f)
                WeatherArt.draw(ctx, c, cur?.sky ?: day.sky, cur?.isDay ?: true, iconBox, -1L)
                val tBox = if (rtl) RectF(mid.left, mid.top, iconBox.left - dp(2f), mid.bottom) else RectF(iconBox.right + dp(2f), mid.top, mid.right, mid.bottom)
                fitText(TempFormat.short(cur?.tempC ?: day.maxC, s.fahrenheit), tBox, pal.panelText, 20f, bold = true, align = Paint.Align.CENTER, shadow = false, tf = numTf)
                fitText("${TempFormat.short(day.maxC, s.fahrenheit)}/${TempFormat.short(day.minC, s.fahrenheit)}", RectF(inner.left, mid.bottom, inner.right, mid.bottom + rowH * 0.9f), withAlpha(pal.panelText, 85), 11f, shadow = false)
                if (s.showTomorrow) com.clockweather.core.weather.TomorrowText.of(cell.forecast, st.now, s.fahrenheit, st.hebrew, short = true)?.let {
                    fitText(it, RectF(inner.left, inner.bottom - rowH * 0.95f, inner.right, inner.bottom), withAlpha(pal.panelText, 75), 10.5f, shadow = false)
                }
            }
        }

        fun drawWeatherPanel(r: RectF) {
            val f = st.forecast
            val box = RectF(r.left, r.top + dp(2f), r.right, r.bottom - dp(2f))
            if (st.extraWeather.isNotEmpty() && f != null) {
                p.reset(); p.isAntiAlias = true; p.color = withAlpha(pal.panel, s.panelAlphaPct)
                c.drawRoundRect(box, dp(14f), dp(14f), p)
                drawWeatherCells(box)
                return
            }
            p.reset(); p.isAntiAlias = true; p.color = withAlpha(pal.panel, s.panelAlphaPct)
            c.drawRoundRect(box, dp(14f), dp(14f), p)
            val day = f?.today(st.now)
            val cur = f?.current
            if (f == null || day == null) {
                fitText(if (st.hebrew) "אין נתוני מזג אוויר" else "No weather data", box, pal.panelText, 12f, shadow = false)
                return
            }
            val iconSize = minOf(box.height() - dp(10f), box.width() * 0.34f)
            val iconTop = box.centerY() - iconSize / 2f
            val iconBox = if (rtl) RectF(box.right - iconSize - dp(6f), iconTop, box.right - dp(6f), iconTop + iconSize)
            else RectF(box.left + dp(6f), iconTop, box.left + dp(6f) + iconSize, iconTop + iconSize)
            WeatherArt.draw(ctx, c, cur?.sky ?: day.sky, cur?.isDay ?: true, iconBox, st.animMs)
            val textLeft = if (rtl) box.left + dp(8f) else iconBox.right + dp(6f)
            val textRight = if (rtl) iconBox.left - dp(6f) else box.right - dp(8f)
            val tempW = dp(70f)
            val tempBox = if (rtl) RectF(textLeft, box.top, textLeft + tempW, box.centerY() + dp(4f)) else RectF(textRight - tempW, box.top, textRight, box.centerY() + dp(4f))
            val nameBox = if (rtl) RectF(textLeft + tempW + dp(4f), box.top + dp(4f), textRight, box.centerY()) else RectF(textLeft, box.top + dp(4f), textRight - tempW - dp(4f), box.centerY())
            val place = s.places.firstOrNull { it.id == s.activePlaceId }?.name ?: ""
            val now = cur?.tempC ?: day.maxC
            fitText(TempFormat.short(now, s.fahrenheit), tempBox, pal.panelText, 26f, bold = true, align = endAlign(), shadow = false, tf = numberTypeface(Typeface.create("sans-serif", Typeface.BOLD)))
            fitText(place, nameBox, pal.panelText, 15f, bold = true, align = startAlign(), shadow = false)
            val lowerLeft = if (rtl) RectF(textLeft + tempW + dp(4f), box.centerY(), textRight, box.bottom - dp(3f)) else RectF(textLeft, box.centerY(), textRight - tempW - dp(4f), box.bottom - dp(3f))
            val left = f.todayRemaining(st.now) ?: day // only what is still ahead today
            val outlook = WeatherOutlook.of(left, s.rainLikelyFromPct)
            val age = Freshness.ageMinutes(f.fetchedAtEpochSec, st.now.epochSecond)
            val staleNote = if (Freshness.level(age) != Freshness.Level.FRESH && f.fetchedAtEpochSec > 0) " · " + Freshness.label(age, st.hebrew) else ""
            val tomorrow = if (s.showTomorrow) com.clockweather.core.weather.TomorrowText.of(f, st.now, s.fahrenheit, st.hebrew) else null
            // in words, not only the chance: first line = rain / snow strength, amount and chance (else the outlook); second line = how hot it feels and the wind
            val words = WeatherWords.widgetLines(f, st.now, s.fahrenheit, st.hebrew)
            val first = words.first ?: (if (s.showOutlook) WeatherOutlook.text(outlook, left.rainChancePct, st.hebrew) else (cur?.sky ?: day.sky).label(st.hebrew))
            val line = first + staleNote + (tomorrow?.let { "  ·  $it" } ?: "")
            val conditions = words.second
            if (conditions != null && lowerLeft.height() >= dp(22f)) {
                val half = lowerLeft.height() / 2f
                fitText(line, RectF(lowerLeft.left, lowerLeft.top, lowerLeft.right, lowerLeft.top + half), withAlpha(pal.panelText, 85), 10.5f, align = startAlign(), shadow = false)
                fitText(conditions, RectF(lowerLeft.left, lowerLeft.top + half, lowerLeft.right, lowerLeft.bottom), withAlpha(pal.panelText, 95), 10.5f, align = startAlign(), shadow = false)
            } else fitText(line, lowerLeft, withAlpha(pal.panelText, 85), 11.5f, align = startAlign(), shadow = false)
            if (s.showHiLo) {
                val hiLo = RectF(if (rtl) textLeft else textRight - tempW, box.centerY(), if (rtl) textLeft + tempW else textRight, box.bottom - dp(3f))
                val txt = "${TempFormat.short(day.maxC, s.fahrenheit)}/${TempFormat.short(day.minC, s.fahrenheit)}"
                fitText(txt, hiLo, withAlpha(pal.panelText, 85), 12f, align = endAlign(), shadow = false)
            }
        }

        fun drawAlarm(r: RectF) {
            val a = st.nextAlarm
            if (!AlarmIndicator.visible(a, st.now, s.alarmShowWithinHours, s.alarmPackage) || a == null) return
            val label = "⏰ " + AlarmIndicator.label(a, st.now, st.zone, use24, st.hebrew)
            loose("alarm", label, RectF(r.left, r.top, r.right, r.bottom), 12f, bold = true)
        }

        /** One quiet row: stopwatch and/or countdown. The widget redraws once a minute, so only minutes are shown. */
        fun drawTimers(r: RectF) {
            if (st.timerLines.isNotEmpty()) loose("timers", st.timerLines.joinToString("    "), RectF(r.left, r.top, r.right, r.bottom), 12f, bold = true)
        }

        /** Text colour with the banner fade applied (the pill stays; only the text fades between items). */
        fun faded(color: Int): Int = (color and 0x00FFFFFF) or (((color ushr 24) * st.fade.coerceIn(0f, 1f)).toInt().coerceIn(0, 255) shl 24)

        /** The small "2/3" at the end side of a rotating banner; returns the room left for the text. */
        fun drawCounter(box: RectF, index: Int, count: Int): RectF {
            val inner = RectF(box.left + dp(10f), box.top, box.right - dp(10f), box.bottom)
            if (count <= 1) return inner
            val w = dp(34f)
            val counter = if (rtl) RectF(inner.left, inner.top, inner.left + w, inner.bottom) else RectF(inner.right - w, inner.top, inner.right, inner.bottom)
            fitText(com.clockweather.core.widget.Rotation.counter(index, count), counter, faded(withAlpha(pal.panelText, 70)), 10f, bold = true, align = endAlign(), shadow = false)
            return if (rtl) RectF(inner.left + w, inner.top, inner.right, inner.bottom) else RectF(inner.left, inner.top, inner.right - w, inner.bottom)
        }

        /** Reminder text colour: yellow shortly before it starts, red just after, else the normal panel ink. */
        fun urgentInk(e: com.clockweather.core.agenda.AgendaEvent): Int {
            val u = Agenda.urgency(e, st.now, s.agendaWarnMin, s.agendaNowRedMin)
            val light = (android.graphics.Color.red(pal.panelText) + android.graphics.Color.green(pal.panelText) + android.graphics.Color.blue(pal.panelText)) > 3 * 128
            return Agenda.urgencyColor(u, light) ?: pal.panelText
        }

        fun drawAgenda(r: RectF) {
            val today = Agenda.forToday(st.agenda, st.now, st.zone, s.agendaIncludeAllDay, s.agendaHideAfterMin)
            if (r.height() > dp(64f)) { drawAgendaList(r, today); return }
            if (today.isEmpty()) return
            val at = st.bannerNow ?: st.now
            val i = com.clockweather.core.widget.Rotation.index(today.size, at.epochSecond, s.agendaRotateSeconds)
            val box = RectF(r.left + dp(6f), r.top + dp(2f), r.right - dp(6f), r.bottom - dp(2f))
            pill(box)
            val text = Agenda.bannerText(today[i], st.now, st.zone, use24, st.hebrew)
            fitText(text, drawCounter(box, i, today.size), faded(urgentInk(today[i])), 12f, shadow = false)
        }

        /**
         * The now-playing banner: a pill in the same style as the agenda banner. Text on the start side (song, and "next" when
         * known), buttons on the end side (play/pause, next). The click zones in widget_clock.xml sit on the same spots
         * (40 dp per button from the end edge), so keep the numbers here and there in step.
         */
        /** Parked vehicles (FindMyCar): name over place; with several vehicles they take turns every 30 s with a fade and a "2/3" counter. */
        fun drawParking(r: RectF) {
            val list = st.parked
            if (list.isEmpty()) return
            val at = st.bannerNow ?: st.now
            val idx = com.clockweather.core.widget.Rotation.index(list.size, at.epochSecond, s.agendaRotateSeconds)
            val v = list[idx]
            val box = RectF(r.left + dp(6f), r.top + dp(2f), r.right - dp(6f), r.bottom - dp(2f))
            pill(box)
            val inner = drawCounter(box, idx, list.size)
            val half = inner.height() / 2f
            val age = com.clockweather.core.parking.ParkedVehicles.age(v, st.now.toEpochMilli(), st.hebrew)
            fitText(com.clockweather.core.parking.ParkedVehicles.title(v) + (if (age.isNotEmpty()) " · $age" else ""), RectF(inner.left, inner.top, inner.right, inner.top + half), faded(pal.panelText), 10.5f, bold = true, align = startAlign(), shadow = false)
            fitText(com.clockweather.core.parking.ParkedVehicles.where(v, st.hebrew), RectF(inner.left, inner.top + half, inner.right, inner.bottom), faded(pal.panelText), 9f, align = startAlign(), shadow = false)
        }

        fun drawMusic(r: RectF) {
            val l = MusicBanner.lines(st.music) ?: return
            val box = RectF(r.left + dp(6f), r.top + dp(2f), r.right - dp(6f), r.bottom - dp(2f))
            pill(box)
            val zone = dp(MUSIC_BUTTON_DP)
            val buttons = if (l.canNext) 2 else 1
            val btnW = zone * buttons
            val textBox = if (rtl) RectF(box.left + btnW, box.top, box.right - dp(10f), box.bottom) else RectF(box.left + dp(10f), box.top, box.right - btnW, box.bottom)
            val align = startAlign()
            val badge = if (l.radio) ArtCache.get(ctx, "radio_badge_default") else null
            val textBox2 = if (badge == null) textBox else {
                val side = minOf(box.height() - dp(6f), dp(24f))
                val bx = if (rtl) textBox.right - side else textBox.left
                p.reset(); p.isAntiAlias = true; p.isFilterBitmap = true
                c.drawBitmap(badge, null, RectF(bx, box.centerY() - side / 2f, bx + side, box.centerY() + side / 2f), p)
                if (rtl) RectF(textBox.left, textBox.top, textBox.right - side - dp(6f), textBox.bottom) else RectF(textBox.left + side + dp(6f), textBox.top, textBox.right, textBox.bottom)
            }
            val nowText = (if (l.radio) (if (st.hebrew) "רדיו · " else "Radio · ") else "") + l.now
            if (l.next != null) {
                val half = textBox2.height() / 2f
                fitText(nowText, RectF(textBox2.left, textBox2.top, textBox2.right, textBox2.top + half), pal.panelText, 10.5f, bold = true, align = align, shadow = false)
                fitText((if (st.hebrew) "הבא: " else "Next: ") + l.next, RectF(textBox2.left, textBox2.top + half, textBox2.right, textBox2.bottom), pal.panelText, 9f, align = align, shadow = false)
            } else fitText(nowText, textBox2, pal.panelText, 11f, bold = true, align = align, shadow = false)
            // Buttons live at the end edge; with RTL they mirror to the left edge (and the order flips: next, then play).
            val first = if (rtl) box.left else box.right - btnW
            val playBox = if (rtl) RectF(first + (if (l.canNext) zone else 0f), box.top, first + (if (l.canNext) zone else 0f) + zone, box.bottom) else RectF(first, box.top, first + zone, box.bottom)
            drawPlayPause(playBox, l.playing)
            if (l.canNext) {
                val nb = if (rtl) RectF(first, box.top, first + zone, box.bottom) else RectF(first + zone, box.top, first + 2 * zone, box.bottom)
                drawNextGlyph(nb)
            }
        }

        private fun drawPlayPause(z: RectF, playing: Boolean) {
            p.reset(); p.isAntiAlias = true; p.color = pal.panelText; p.style = Paint.Style.FILL
            val s2 = dp(7f); val cx = z.centerX(); val cy = z.centerY()
            if (playing) { // pause = two bars
                c.drawRoundRect(RectF(cx - s2 * 0.75f, cy - s2, cx - s2 * 0.15f, cy + s2), dp(1f), dp(1f), p)
                c.drawRoundRect(RectF(cx + s2 * 0.15f, cy - s2, cx + s2 * 0.75f, cy + s2), dp(1f), dp(1f), p)
            } else { // play = triangle (always points right: media icons are not mirrored)
                val path = android.graphics.Path().apply { moveTo(cx - s2 * 0.6f, cy - s2); lineTo(cx + s2, cy); lineTo(cx - s2 * 0.6f, cy + s2); close() }
                c.drawPath(path, p)
            }
        }

        private fun drawNextGlyph(z: RectF) {
            p.reset(); p.isAntiAlias = true; p.color = pal.panelText; p.style = Paint.Style.FILL
            val s2 = dp(6f); val cx = z.centerX(); val cy = z.centerY()
            val path = android.graphics.Path().apply { moveTo(cx - s2, cy - s2); lineTo(cx + s2 * 0.6f, cy); lineTo(cx - s2, cy + s2); close() }
            c.drawPath(path, p)
            c.drawRoundRect(RectF(cx + s2 * 0.7f, cy - s2, cx + s2 * 1.1f, cy + s2), dp(1f), dp(1f), p)
        }

        /** Tall agenda widget: the day's events as rows, ongoing first. */
        fun drawAgendaList(r: RectF, today: List<com.clockweather.core.agenda.AgendaEvent>) {
            val rowH = dp(30f)
            val rows = (r.height() / rowH).toInt().coerceAtLeast(1)
            if (today.isEmpty()) { fitText(if (st.hebrew) "אין אירועים להיום" else "No events today", r, ink, 13f); return }
            today.take(rows).forEachIndexed { i, e ->
                val box = RectF(r.left + dp(6f), r.top + i * rowH + dp(2f), r.right - dp(6f), r.top + (i + 1) * rowH - dp(2f))
                pill(box)
                fitText(Agenda.bannerText(e, st.now, st.zone, use24, st.hebrew), RectF(box.left + dp(10f), box.top, box.right - dp(10f), box.bottom), urgentInk(e), 12f, align = startAlign(), shadow = false)
            }
        }

        /** The slim strip: time on the start side, date + outlook in the middle, icon and temperature on the end side. */
        fun drawStrip(r: RectF) {
            val f = st.forecast; val day = f?.today(st.now); val cur = f?.current
            val third = r.width() * 0.34f
            val timeBox = if (rtl) RectF(r.right - third, r.top, r.right, r.bottom) else RectF(r.left, r.top, r.left + third, r.bottom)
            val endBox = if (rtl) RectF(r.left, r.top, r.left + third, r.bottom) else RectF(r.right - third, r.top, r.right, r.bottom)
            val mid = RectF(if (rtl) endBox.right else timeBox.right, r.top, if (rtl) timeBox.left else endBox.left, r.bottom)
            drawBigText(timeBox, timeText(), numberTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL)))
            val dateRows = ArrayList<String>()
            if (s.showGregorianDate) dateRows += DateTimeFormatter.ofPattern(if (st.hebrew) "EEE, d בMMM" else "EEE, d MMM", if (st.hebrew) Locale("he") else Locale.ENGLISH).format(local)
            if (s.showHebrewDate) dateRows += HebrewDateFormat.full(HebrewDateFormat.hebrewDateAt(local.toLocalDate(), local.toLocalTime(), day?.sunset?.toLocalTime(), s.rollHebrewAtSunset), st.hebrew, withYear = false)
            val half = mid.height() / 2f
            dateRows.take(2).forEachIndexed { i, t -> fitText(t, RectF(mid.left, mid.top + i * half, mid.right, mid.top + (i + 1) * half), ink, 11.5f) }
            if (day != null && s.showWeather) {
                val icon = RectF(endBox.left, endBox.top + dp(4f), endBox.left + endBox.height() - dp(8f), endBox.bottom - dp(4f))
                val iconBox = if (rtl) RectF(endBox.left, icon.top, endBox.left + icon.height(), icon.bottom) else RectF(endBox.right - icon.height(), icon.top, endBox.right, icon.bottom)
                WeatherArt.draw(ctx, c, cur?.sky ?: day.sky, cur?.isDay ?: true, iconBox, st.animMs)
                val tBox = if (rtl) RectF(iconBox.right, endBox.top, endBox.right, endBox.bottom) else RectF(endBox.left, endBox.top, iconBox.left, endBox.bottom)
                fitText(TempFormat.short(cur?.tempC ?: day.maxC, s.fahrenheit), tBox, ink, 20f, bold = true, tf = numberFont.family?.let { numberTypeface(Typeface.DEFAULT) })
            }
        }

        /** The next six hours: time, small illustration, temperature, and a thin bar whose length is the chance of rain. */
        fun drawHourly(r: RectF) {
            val f = st.forecast ?: return
            val nowLocal = st.now.atZone(f.zone).toLocalDateTime().truncatedTo(java.time.temporal.ChronoUnit.HOURS)
            val next = f.hours.filter { !it.time.isBefore(nowLocal.plusHours(1)) }.take(6)
            if (next.isEmpty()) return
            pill(r)
            // compact: small icon, then hour above temperature; a thin rain bar sits on the bottom edge
            val cell = r.width() / next.size
            next.forEachIndexed { i, h ->
                val x = if (rtl) r.right - (i + 1) * cell else r.left + i * cell
                val box = RectF(x, r.top, x + cell, r.bottom)
                val icon = minOf(box.height() - dp(6f), cell * 0.4f, dp(18f))
                val iconBox = if (rtl) RectF(box.right - dp(3f) - icon, box.centerY() - icon / 2f, box.right - dp(3f), box.centerY() + icon / 2f)
                              else RectF(box.left + dp(3f), box.centerY() - icon / 2f, box.left + dp(3f) + icon, box.centerY() + icon / 2f)
                WeatherArt.draw(ctx, c, h.sky, h.isDay, iconBox, 0L)
                val tx = if (rtl) RectF(box.left, box.top, iconBox.left - dp(1f), box.bottom) else RectF(iconBox.right + dp(1f), box.top, box.right, box.bottom)
                val half = (tx.height() - dp(3f)) / 2f
                fitText(DateTimeFormatter.ofPattern(if (use24) "HH" else "ha", Locale.ENGLISH).format(h.time), RectF(tx.left, tx.top + dp(1f), tx.right, tx.top + dp(1f) + half), withAlpha(ink, 80), 8.5f)
                fitText(TempFormat.short(h.tempC, s.fahrenheit), RectF(tx.left, tx.top + dp(1f) + half, tx.right, tx.bottom - dp(2f)), ink, 10.5f, bold = true)
                val pct = (h.rainChancePct ?: 0).coerceIn(0, 100)
                if (pct > 0) {
                    val full = cell * 0.7f
                    val x0 = box.centerX() - full / 2f
                    p.reset(); p.isAntiAlias = true; p.color = 0xFF4FC3F7.toInt()
                    c.drawRoundRect(RectF(x0, box.bottom - dp(2.5f), x0 + full * pct / 100f, box.bottom - dp(0.5f)), dp(1f), dp(1f), p)
                }
            }
        }

        /** Shabbat / holiday / fast times, one line per chosen place, stacked inside the row. */
        fun drawTimes(r: RectF) {
            val ls = st.timesLines.take(3)
            if (ls.isEmpty()) return
            val rowH = r.height() / ls.size
            ls.forEachIndexed { i, text -> loose("times", text, RectF(r.left, r.top + i * rowH, r.right, r.top + (i + 1) * rowH), if (ls.size > 1) 10.5f else 11.5f, bold = true) }
        }

        fun drawWorld(r: RectF) {
            val zones = s.worldClocks.map { ClockZone(it.zoneId, it.label) }
            val lines = zones.mapNotNull { WorldClock.line(st.now, st.zone, it, use24) }
            if (lines.isEmpty()) return
            val cell = r.width() / lines.size
            lines.forEachIndexed { i, ln ->
                val shift = WorldClock.shiftText(ln.dayShift, st.hebrew)
                val txt = "${ln.label} ${ln.time}" + if (shift.isNotEmpty()) " ($shift)" else ""
                loose("world", txt, RectF(r.left + i * cell, r.top, r.left + (i + 1) * cell, r.bottom), 11.5f)
            }
        }

        fun drawFooter(r: RectF) {
            val parts = ArrayList<String>()
            if (s.showSunTimes) {
                val day = st.forecast?.today(st.now)
                val sr = day?.sunrise?.toLocalTime(); val ss = day?.sunset?.toLocalTime()
                val calc = if (sr == null || ss == null) s.places.firstOrNull { it.id == s.activePlaceId }?.let { SunTimes.compute(local.toLocalDate(), it.lat, it.lon, st.zone) } else null
                val rise = sr ?: calc?.sunrise; val set = ss ?: calc?.sunset
                val fmt = DateTimeFormatter.ofPattern(if (use24) "HH:mm" else "h:mm a", Locale.ENGLISH)
                if (rise != null && set != null) parts += "☀↑ ${fmt.format(rise)}   ☀↓ ${fmt.format(set)}"
                if (s.showNightfall) s.places.firstOrNull { it.id == s.activePlaceId }?.let { p ->
                    Zmanim.of(local.toLocalDate(), p.lat, p.lon, st.zone)?.let { z ->
                        if (Zmanim.isCandleLightingDay(local.toLocalDate())) parts += "🕯 ${fmt.format(z.candleLighting)}"
                        z.nightfall?.let { parts += "🌙 ${fmt.format(it)}" }
                    }
                }
            }
            if (s.showSteps && st.steps != null) parts += "👣 ${"%,d".format(st.steps)}"
            if (parts.isNotEmpty()) loose("footer", parts.joinToString("    "), r, 11.5f)
        }

        fun mix(a: Int, b: Int, t: Float): Int {
            fun ch(shift: Int) = (((a shr shift) and 0xFF) * (1f - t) + ((b shr shift) and 0xFF) * t).toInt().coerceIn(0, 255)
            return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
        }
        fun withAlpha(color: Int, pct: Int): Int = (color and 0x00FFFFFF) or ((pct.coerceIn(0, 100) * 255 / 100) shl 24)
    }
}
