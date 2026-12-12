package com.clockweather.core.widget

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WidgetWizardTest {
    @Test fun smallWeatherTileOffersNoClockSwitchButClassicDoes() {
        val tile = WidgetWizard.options(WidgetKind.TILE_WEATHER).map { it.id }
        assertFalse("clock" in tile); assertFalse("weather" in tile) // forced on: nothing to ask
        assertTrue("clock" in WidgetWizard.options(WidgetKind.CLASSIC).map { it.id })
        assertTrue("weather" in WidgetWizard.options(WidgetKind.CLASSIC).map { it.id })
    }

    @Test fun stripHasNoOptionsAndKeepsItsStyle() {
        assertTrue(WidgetWizard.options(WidgetKind.STRIP).isEmpty())
        assertTrue(WidgetWizard.hasClockStyle(WidgetKind.STRIP))
        assertFalse(WidgetWizard.hasClockStyle(WidgetKind.TILE_WEATHER))
    }

    @Test fun needsFollowTheSwitchedOnOptions() {
        val s = WidgetSettings(showWeather = true, showAgenda = true, showSteps = false, showParkingRow = false, showMusic = false, showSunTimes = false, showShabbatTimes = false)
        val n = WidgetWizard.needs(WidgetKind.CLASSIC, s)
        assertTrue(Need.LOCATION in n && Need.CALENDAR in n)
        assertFalse(Need.STEPS in n || Need.MUSIC_APP in n || Need.PARKING_APP in n)
        assertEquals(n.size, n.toSet().size)
    }

    @Test fun sizeAdviceGrowsWithContent() {
        val few = WidgetSettings(showWeather = false, showAlarm = false, showAgenda = false, showSunTimes = false, showWorldClocks = false, showShabbatTimes = false)
        val many = WidgetSettings(showWeather = true, showAlarm = true, showAgenda = true, showSunTimes = true, showHourly = true)
        val a = WidgetWizard.recommendSize(WidgetKind.CLASSIC, few, 250, 160)
        val b = WidgetWizard.recommendSize(WidgetKind.CLASSIC, many, 250, 160)
        assertTrue(b.cellsHigh >= a.cellsHigh, "${b.cellsHigh} vs ${a.cellsHigh}")
        assertEquals(4, b.cellsWide)
        assertEquals(2, WidgetWizard.recommendSize(WidgetKind.TILE_CLOCK, few, 110, 110).cellsWide)
    }

    @Test fun bestKindMatchesContent() {
        val clockOnly = WidgetSettings(showClock = true, showWeather = false, showAlarm = false, showAgenda = false, showSunTimes = false, showShabbatTimes = false, showWorldClocks = false, showSteps = false, showMusic = false, showTimers = false, showParkingRow = false)
        assertEquals(WidgetKind.TILE_CLOCK, WidgetWizard.bestKind(WidgetKind.CLASSIC, clockOnly))
        assertEquals(WidgetKind.WIDE_CLOCK_WEATHER, WidgetWizard.bestKind(WidgetKind.CLASSIC, clockOnly.copy(showWeather = true)))
        assertEquals(WidgetKind.CLASSIC, WidgetWizard.bestKind(WidgetKind.CLASSIC, clockOnly.copy(showWeather = true, showAgenda = true)))
        // a tile forces its own content, so what the global settings say about weather does not matter to it
        assertEquals(WidgetKind.TILE_CLOCK, WidgetWizard.bestKind(WidgetKind.TILE_CLOCK, clockOnly.copy(showWeather = true, showAgenda = true)))
    }

    @Test fun overrideStoresOnlyDifferences() {
        val g = WidgetSettings()
        assertTrue(WidgetWizard.toOverride(g, g).isEmpty)
        val o = WidgetWizard.toOverride(g, g.copy(showAgenda = !g.showAgenda, clockStyle = ClockStyle.ANALOG))
        assertEquals(!g.showAgenda, o.showAgenda); assertEquals(ClockStyle.ANALOG, o.clockStyle); assertEquals(null, o.showWeather)
        assertEquals(g.copy(showAgenda = !g.showAgenda, clockStyle = ClockStyle.ANALOG), o.applyTo(g))
    }
}
