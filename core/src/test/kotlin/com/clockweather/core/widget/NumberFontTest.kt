package com.clockweather.core.widget

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NumberFontTest {
    @Test fun unknownIdFallsBackToDefault() { assertEquals(NumberFont.DEFAULT, NumberFont.byId("nope")) }
    @Test fun idsAreUniqueAndNamed() {
        assertEquals(NumberFont.values().size, NumberFont.values().map { it.id }.toSet().size)
        assertTrue(NumberFont.values().all { it.he.isNotBlank() && it.en.isNotBlank() })
    }
    @Test fun settingsRepairBadValues() {
        val s = WidgetSettings(numberFont = "zzz", weatherPlaceCount = 9, ignoredAlarmPackages = listOf("com.a.b", "bad pkg!", "com.a.b", "")).sanitized()
        assertEquals("default", s.numberFont); assertEquals(WidgetSettings.MAX_WEATHER_PLACES, s.weatherPlaceCount)
        assertEquals(listOf("com.a.b", "badpkg"), s.ignoredAlarmPackages)
        assertEquals(1, WidgetSettings(weatherPlaceCount = 0).sanitized().weatherPlaceCount)
    }
    @Test fun oldStoredSettingsStillLoad() {
        val s = WidgetSettings.decode("{\"clockStyle\":\"DIGITAL\"}")
        assertEquals(1, s.weatherPlaceCount); assertEquals(false, s.showTomorrow); assertEquals(true, s.autoUpdateCheck)
    }
}
