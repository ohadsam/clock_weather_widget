package com.clockweather.core.widget

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ThemesTest {
    @Test fun everyThemeUsesKnownPaletteAndSurvivesSanitising() {
        for (t in Themes.ALL) {
            val s = t.apply(WidgetSettings())
            assertNotNull(Palettes.byId(s.paletteId), t.id)
            assertEquals(s, s.sanitized(), t.id)
        }
    }

    @Test fun idsAreUniqueAndOtherChoicesStay() {
        assertEquals(Themes.ALL.size, Themes.ALL.map { it.id }.toSet().size)
        val mine = WidgetSettings(fahrenheit = true, showSteps = true)
        val out = Themes.ALL.first().apply(mine)
        assertTrue(out.fahrenheit && out.showSteps)
    }
}
