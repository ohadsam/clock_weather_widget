package com.clockweather.core.widget

/**
 * Banners that have more than one item (today's events, parked vehicles) take turns: each item stays for the chosen number of seconds,
 * then the next one fades in, and after the last one the first comes back. The item is a pure function of the clock, so the widget,
 * the in-app preview and the tests always agree on which one is showing; a counter like "2/3" says where in the list the banner is.
 *
 * Only periods that divide a minute are offered, so every turn lands on a minute boundary too and the widget needs no timer other than
 * its own tick. The shorter the period, the more often the phone wakes up: 10 and 15 s are marked as battery-hungry in settings.
 */
object Rotation {
    const val DEFAULT_SEC = 30
    /** Seconds an item stays: all divide 60. 60 means "one turn per minute" (no extra wake-ups at all). */
    val ALLOWED: List<Int> = listOf(10, 15, 20, 30, 60)

    /** A stored value that is not on the list (old settings, hand-edited backups) becomes the default. */
    fun valid(sec: Int): Int = if (sec in ALLOWED) sec else DEFAULT_SEC

    /** True for the periods that wake the phone often enough to cost noticeable battery. */
    fun costsBattery(sec: Int): Boolean = valid(sec) <= 15

    /** Wake-ups per hour needed on top of the normal minute tick. */
    fun extraWakeupsPerHour(sec: Int): Int = (3600 / valid(sec)) - 60

    /** Which of [count] items shows at [epochSec] (0 when there is nothing to rotate). */
    fun index(count: Int, epochSec: Long, periodSec: Int = DEFAULT_SEC): Int =
        if (count <= 1) 0 else Math.floorMod(epochSec / valid(periodSec), count.toLong()).toInt()

    fun rotates(count: Int): Boolean = count > 1

    /** "2/3": the position of item [index] (0-based) among [count]; empty when there is only one. */
    fun counter(index: Int, count: Int): String = if (count > 1) "${index + 1}/$count" else ""

    /** Opacity of the banner text over a fade of [steps] frames out and [steps] in: 1 -> 0 then 0 -> 1 (the last frame is fully visible). */
    fun fadeAlpha(frame: Int, steps: Int): Float {
        val f = frame.coerceIn(0, 2 * steps - 1)
        return if (f < steps) 1f - f / steps.toFloat() else (f - steps + 1) / steps.toFloat()
    }
}
