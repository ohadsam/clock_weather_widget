package com.clockweather.core.widget

/**
 * Banners that have more than one item (today's events, parked vehicles) take turns: each item stays for [PERIOD_SEC] seconds, then the
 * next one fades in, and after the last one the first comes back. The item is a pure function of the clock, so the widget, the in-app
 * preview and the tests always agree on which one is showing; a counter like "2/3" says where in the list the banner is.
 */
object Rotation {
    const val PERIOD_SEC = 30L

    /** Which of [count] items shows at [epochSec] (0 when there is nothing to rotate). */
    fun index(count: Int, epochSec: Long): Int = if (count <= 1) 0 else Math.floorMod(epochSec / PERIOD_SEC, count.toLong()).toInt()

    fun rotates(count: Int): Boolean = count > 1

    /** "2/3": the position of item [index] (0-based) among [count]; empty when there is only one. */
    fun counter(index: Int, count: Int): String = if (count > 1) "${index + 1}/$count" else ""

    /** Opacity of the banner text over a fade of [steps] frames in and [steps] out: frame 0..2*steps-1 -> 1..0 then 0..1 (never fully hidden at rest). */
    fun fadeAlpha(frame: Int, steps: Int): Float {
        val f = frame.coerceIn(0, 2 * steps - 1)
        return if (f < steps) 1f - f / steps.toFloat() else (f - steps + 1) / steps.toFloat()
    }
}
