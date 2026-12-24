package com.clockweather.core.widget

/**
 * The optional "system clock" mode: the time is a real Android `TextClock` inside the widget (the launcher updates it itself on the system minute tick, exactly like
 * the stock clock widgets), instead of digits painted into the widget picture by the app's own alarm. Only plain text clocks can be done that way, so this decides
 * when it applies and which of the prepared fonts matches. Pure; the app draws the view.
 */
object NativeClock {
    enum class Face { THIN, BLACK, MONO, LIGHT }

    /** The font face of the native clock, or null when the picture clock is used (option off, or a look a TextClock cannot reproduce). */
    fun face(s: WidgetSettings): Face? {
        if (!s.nativeClock || s.numberFont != "default") return null
        return when (s.clockStyle) {
            ClockStyle.DIGITAL -> when {
                s.goldenClock || s.digitalStyle == "stacked" || s.digitalStyle == "pill" -> null
                s.digitalStyle == "bold" -> Face.BLACK
                s.digitalStyle == "mono" -> Face.MONO
                else -> Face.THIN
            }
            ClockStyle.MINIMAL -> Face.LIGHT
            else -> null
        }
    }

    /** Vertical box of the clock in dp: top offset and height (the minimal look uses 70 % of the clock section, as the picture clock does). */
    data class Box(val topDp: Float, val heightDp: Float)

    fun box(plan: LayoutPlan, s: WidgetSettings): Box? {
        if (Section.CLOCK !in plan) return null
        var y = 0f
        for (sec in plan.sections) {
            val h = if (sec == plan.flex) plan.clockHeightDp.toFloat() else WidgetLayout.costDp(sec).toFloat()
            if (sec == Section.CLOCK) return Box(y, if (s.clockStyle == ClockStyle.MINIMAL) h * 0.7f else h)
            y += h
        }
        return null
    }

    /** Time pattern for [TextClock]: 24 h "HH:mm", 12 h "h:mm". */
    fun pattern(use24h: Boolean): String = if (use24h) "HH:mm" else "h:mm"
}
