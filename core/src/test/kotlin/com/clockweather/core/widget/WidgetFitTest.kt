package com.clockweather.core.widget

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WidgetFitTest {
    private val rich = WidgetSettings(showAlarm = true, showAgenda = true, showSunTimes = true, showWeather = true, showWorldClocks = false)

    @Test fun bigWidgetFitsEverything() {
        val r = WidgetFit.analyze(360, 520, rich, WidgetKind.CLASSIC)
        assertTrue(r.fits)
        assertNull(r.upgradeTo)
    }

    @Test fun smallClassicDropsRowsAndAsksForMoreHeight() {
        val r = WidgetFit.analyze(200, 110, rich, WidgetKind.CLASSIC)
        assertFalse(r.fits)
        assertTrue(r.needHeightDp > 110)
        assertTrue(r.needCellsHigh >= 2)
        // at the suggested height every wanted section is placed
        assertTrue(WidgetFit.analyze(200, r.needHeightDp, rich, WidgetKind.CLASSIC).fits)
    }

    @Test fun narrowWidgetBlocksTheWeatherPanelByWidth() {
        val r = WidgetFit.analyze(110, 300, rich, WidgetKind.WEATHER)
        assertTrue(r.widthBlocks)
    }

    @Test fun smallTilesSuggestTheBiggerKind() {
        val r = WidgetFit.analyze(110, 60, rich.copy(showWeather = true), WidgetKind.TILE_NEXT)
        if (!r.fits) assertEquals(WidgetKind.CLASSIC, r.upgradeTo)
        assertEquals(WidgetKind.WIDE_CLOCK_WEATHER, WidgetKind.TILE_CLOCK.upgrade())
        assertNull(WidgetKind.CLASSIC.upgrade())
    }

    @Test fun everyTileShowsSomethingAndNeverIsEmpty() {
        for (k in WidgetKind.values()) {
            val p = WidgetLayout.plan(160, 110, rich, k)
            assertTrue(p.sections.isNotEmpty(), k.id)
        }
    }

    @Test fun tileShapesAreFocused() {
        val c = WidgetKind.TILE_CLOCK.shape(rich)
        assertTrue(c.showClock); assertFalse(c.showWeather); assertFalse(c.showAlarm)
        val w = WidgetKind.TILE_WEATHER.shape(rich)
        assertFalse(w.showClock); assertTrue(w.showWeather)
        val d = WidgetKind.TILE_DATE.shape(rich)
        assertFalse(d.showClock); assertTrue(d.showHebrewDate); assertFalse(d.showWeather)
        assertNotNull(WidgetLayout.plan(160, 80, rich, WidgetKind.TILE_DATE).sections.firstOrNull())
    }

    @Test fun cellMath() { assertEquals(1, WidgetFit.cellsFor(40)); assertEquals(2, WidgetFit.cellsFor(130)); assertEquals(4, WidgetFit.cellsFor(270)) }

    @Test fun roomyWidgetSuggestsSmaller() {
        val few = WidgetSettings(showWeather = false, showAlarm = false, showAgenda = false, showSunTimes = false, showWorldClocks = false)
        val r = WidgetFit.analyze(250, 420, few, WidgetKind.CLASSIC)
        assertTrue(r.fits); assertTrue(r.roomy, "spare=${r.spareCells}")
        val tight = WidgetFit.analyze(250, r.minHeightDp, few, WidgetKind.CLASSIC)
        assertFalse(tight.roomy)
    }
}
