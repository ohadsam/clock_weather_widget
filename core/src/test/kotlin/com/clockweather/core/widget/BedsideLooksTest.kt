package com.clockweather.core.widget

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BedsideLooksTest {
    @Test fun idsUniqueAndBothFamiliesExist() {
        assertEquals(BedsideLooks.ALL.size, BedsideLooks.ALL.map { it.id }.toSet().size)
        assertTrue(BedsideLooks.ALL.count { it.night } >= 4); assertTrue(BedsideLooks.ALL.count { !it.night } >= 4)
    }
    @Test fun nightLooksAreDimDeskLooksAreBrighter() {
        for (l in BedsideLooks.ALL) assertTrue(if (l.night) l.bright <= 0.05f else l.bright >= 0.5f, l.id)
    }
    @Test fun everyLayoutIsUsed() = assertEquals(BedsideLayout.values().toSet(), BedsideLooks.ALL.map { it.layout }.toSet())
    @Test fun settingsSanitize() {
        val s = WidgetSettings(bedsideLook = "zzz", bedsideItems = "temp, date ,nope,alarm").sanitized()
        assertEquals("night_white", s.bedsideLook)
        assertEquals("temp,date,alarm", s.bedsideItems)
        assertEquals(setOf(BedsideItem.TEMP, BedsideItem.DATE, BedsideItem.ALARM), BedsideItem.parse(s.bedsideItems))
        assertEquals("", WidgetSettings(bedsideItems = "").sanitized().bedsideItems)
    }
    @Test fun contrastOfInkOnBackground() {
        fun lum(c: Int): Double { fun ch(v: Int): Double { val x = v / 255.0; return if (x <= 0.03928) x / 12.92 else Math.pow((x + 0.055) / 1.055, 2.4) }
            return 0.2126 * ch((c shr 16) and 255) + 0.7152 * ch((c shr 8) and 255) + 0.0722 * ch(c and 255) }
        for (l in BedsideLooks.ALL.filter { !it.night }) {
            val a = lum(l.ink) + 0.05; val b = lum(l.top) + 0.05; val b2 = lum(l.bottom) + 0.05
            assertTrue(maxOf(a, b) / minOf(a, b) >= 4.5 && maxOf(a, b2) / minOf(a, b2) >= 4.5, "contrast ${l.id}")
        }
    }

    @Test fun buttonsAndModeLooks() {
        assertEquals("night", BedsideButtons.valid("zzz"))
        assertTrue(BedsideButtons.night("both") && BedsideButtons.desk("both") && BedsideButtons.count("both") == 2)
        assertTrue(!BedsideButtons.night("desk") && BedsideButtons.desk("desk") && BedsideButtons.count("none") == 0)
        // each mode only ever shows its own kind of look
        assertTrue(BedsideLooks.forMode(true, "desk_ocean", "desk_ocean").night)
        assertTrue(!BedsideLooks.forMode(false, "night_red", "night_red").night)
        assertEquals("night_red", BedsideLooks.forMode(true, "night_red", "desk_forest").id)
        assertEquals("desk_forest", BedsideLooks.forMode(false, "night_red", "desk_forest").id)
    }

    @Test fun oldDeskLookInBedsideLookMovesToDeskLook() {
        val s = WidgetSettings(bedsideLook = "desk_ocean").sanitized()
        assertEquals("night_white", s.bedsideLook)
        assertEquals("desk_ocean", s.deskLook)
        assertEquals("desk_forest", WidgetSettings(deskLook = "desk_forest").sanitized().deskLook)
        assertEquals("desk_sunrise", WidgetSettings(deskLook = "night_red").sanitized().deskLook)
    }

    @Test fun timeNeverOverflowsAPhoneWidth() {
        // 360 dp wide, "20:18" (5 chars): the cards look needs 8 em-widths; the size must shrink, never exceed the cap
        val cards = BedsideLooks.fitSp(360f - 56f, 5f + 3f, 100f)
        assertTrue(cards < 100f && cards * 8 * 0.58f <= 304.5f)
        assertEquals(130f, BedsideLooks.fitSp(2000f, 5f, 130f))
        assertTrue(BedsideLooks.narrow(360f) && !BedsideLooks.narrow(900f))
        assertTrue(BedsideLooks.fitSp(10f, 5f, 130f) >= 24f)
    }
}
