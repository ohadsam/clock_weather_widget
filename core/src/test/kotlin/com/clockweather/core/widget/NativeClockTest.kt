package com.clockweather.core.widget

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NativeClockTest {
    private val on = WidgetSettings().copy(nativeClock = true, clockStyle = ClockStyle.DIGITAL, digitalStyle = "thin")

    @Test fun offByDefault() { assertEquals(false, WidgetSettings().nativeClock); assertNull(NativeClock.face(WidgetSettings())) }

    @Test fun plainDigitalAndMinimalCanBeNative() {
        assertEquals(NativeClock.Face.THIN, NativeClock.face(on))
        assertEquals(NativeClock.Face.BLACK, NativeClock.face(on.copy(digitalStyle = "bold")))
        assertEquals(NativeClock.Face.MONO, NativeClock.face(on.copy(digitalStyle = "mono")))
        assertEquals(NativeClock.Face.LIGHT, NativeClock.face(on.copy(clockStyle = ClockStyle.MINIMAL)))
    }

    @Test fun looksATextClockCannotDrawStayPictures() {
        assertNull(NativeClock.face(on.copy(clockStyle = ClockStyle.FLIP)))
        assertNull(NativeClock.face(on.copy(clockStyle = ClockStyle.ANALOG)))
        assertNull(NativeClock.face(on.copy(clockStyle = ClockStyle.POCKET)))
        assertNull(NativeClock.face(on.copy(digitalStyle = "stacked")))
        assertNull(NativeClock.face(on.copy(digitalStyle = "pill")))
        assertNull(NativeClock.face(on.copy(goldenClock = true)))
        assertNull(NativeClock.face(on.copy(numberFont = "serif")))
    }

    @Test fun boxSitsInsideTheWidget() {
        val s = on
        val plan = WidgetLayout.plan(300, 160, s)
        val box = assertNotNull(NativeClock.box(plan, s))
        assertTrue(box.topDp >= 0f && box.heightDp > 0f && box.topDp + box.heightDp <= 160f, "$box")
    }

    @Test fun patterns() { assertEquals("HH:mm", NativeClock.pattern(true)); assertEquals("h:mm", NativeClock.pattern(false)) }
}
