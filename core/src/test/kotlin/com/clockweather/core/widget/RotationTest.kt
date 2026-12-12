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
        assertEquals(30_000L, TickMath.nextTickMs(1L, true)); assertEquals(60_000L, TickMath.nextTickMs(30_000L, true))
        assertEquals(60_000L, TickMath.nextTickMs(1L, false))
        assertTrue(TickMath.isHalfTick(60_000L + 31_000L)); assertFalse(TickMath.isHalfTick(60_000L + 2_000L)); assertFalse(TickMath.isHalfTick(60_000L * 7 + 55_000L))
    }
}
