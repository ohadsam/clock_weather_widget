package com.clockweather.core.widget

import com.clockweather.core.clock.TickMath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RotationTest {
    @Test fun cyclesThroughEveryItemAndComesBack() {
        val seen = (0 until 6).map { Rotation.index(3, 1_000_000L + it * 30L) }
        assertEquals(3, seen.toSet().size)
        assertEquals(seen[0], seen[3]); assertEquals(seen[1], seen[4])
    }
    @Test fun staysPutInsideAWindowAndSingleItemNeverRotates() {
        assertEquals(Rotation.index(4, 1200L), Rotation.index(4, 1229L))
        assertEquals(0, Rotation.index(1, 999L)); assertEquals(0, Rotation.index(0, 999L))
        assertFalse(Rotation.rotates(1)); assertTrue(Rotation.rotates(2))
    }
    @Test fun counterText() { assertEquals("2/3", Rotation.counter(1, 3)); assertEquals("", Rotation.counter(0, 1)) }
    @Test fun fadeGoesOutThenIn() {
        val a = (0 until 6).map { Rotation.fadeAlpha(it, 3) }
        assertEquals(1f, a[0]); assertTrue(a[1] < a[0] && a[2] < a[1]); assertEquals(1f, a[5]); assertTrue(a[3] < a[4] && a[4] < a[5])
        assertTrue(a.all { it in 0f..1f })
    }
    @Test fun tickBoundaries() {
        assertEquals(30_000L, TickMath.nextTickMs(1L, 30)); assertEquals(60_000L, TickMath.nextTickMs(30_000L, 30))
        assertEquals(10_000L, TickMath.nextTickMs(1L, 10)); assertEquals(20_000L, TickMath.nextTickMs(10_000L, 10))
        assertEquals(60_000L, TickMath.nextTickMs(1L, 0)); assertEquals(60_000L, TickMath.nextTickMs(1L, 60))
        // the minute tick of this minute already ran -> a rotation turn; not yet (even if the tick is very late) -> the minute tick
        assertTrue(TickMath.isRotationTick(60_000L + 31_000L, 30, 60_000L + 2_000L))
        assertFalse(TickMath.isRotationTick(60_000L + 31_000L, 30, 5_000L)) // late minute tick: still the minute tick
        assertFalse(TickMath.isRotationTick(60_000L + 2_000L, 30, 5_000L))
        assertTrue(TickMath.isRotationTick(60_000L + 12_000L, 10, 60_000L + 1_000L)); assertFalse(TickMath.isRotationTick(70_000L, 0, 61_000L))
    }

    @Test fun onlyPeriodsThatDivideAMinuteAreAllowed() {
        for (p in Rotation.ALLOWED) assertEquals(0, 60 % p, "$p")
        assertEquals(30, Rotation.valid(8)); assertEquals(30, Rotation.valid(0)); assertEquals(15, Rotation.valid(15))
        assertEquals(20, WidgetSettings(agendaRotateSeconds = 20).sanitized().agendaRotateSeconds)
        assertEquals(30, WidgetSettings(agendaRotateSeconds = 7).sanitized().agendaRotateSeconds)
    }
    @Test fun batteryNoteForShortPeriods() {
        assertTrue(Rotation.costsBattery(10) && Rotation.costsBattery(15)); assertFalse(Rotation.costsBattery(20)); assertFalse(Rotation.costsBattery(30))
        assertEquals(0, Rotation.extraWakeupsPerHour(60)); assertEquals(60, Rotation.extraWakeupsPerHour(30)); assertEquals(300, Rotation.extraWakeupsPerHour(10))
    }
    @Test fun indexFollowsThePeriod() {
        assertEquals(0, Rotation.index(3, 0L, 10)); assertEquals(1, Rotation.index(3, 10L, 10)); assertEquals(2, Rotation.index(3, 25L, 10)); assertEquals(0, Rotation.index(3, 30L, 10))
        assertEquals(0, Rotation.index(3, 29L, 30)); assertEquals(1, Rotation.index(3, 30L, 30))
    }
}
