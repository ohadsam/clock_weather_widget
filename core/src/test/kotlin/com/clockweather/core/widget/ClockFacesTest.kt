package com.clockweather.core.widget

import kotlin.test.Test
import kotlin.test.assertEquals

class ClockFacesTest {
    @Test fun unknownIdsFallBackAndSanitizeKeepsValidOnes() {
        val s = WidgetSettings(analogFace = "nope", analogHands = "zzz", digitalStyle = "??").sanitized()
        assertEquals("classic", s.analogFace); assertEquals("round", s.analogHands); assertEquals("thin", s.digitalStyle)
        val ok = WidgetSettings(analogFace = "roman", analogHands = "sword", digitalStyle = "stacked").sanitized()
        assertEquals("roman", ok.analogFace); assertEquals("sword", ok.analogHands); assertEquals("stacked", ok.digitalStyle)
    }
    @Test fun idsUnique() {
        assertEquals(AnalogFace.values().size, AnalogFace.values().map { it.id }.toSet().size)
        assertEquals(DigitalStyle.values().size, DigitalStyle.values().map { it.id }.toSet().size)
        assertEquals(AnalogHands.values().size, AnalogHands.values().map { it.id }.toSet().size)
    }
    @Test fun roman() { assertEquals("IV", DialNumerals.roman(4)); assertEquals("XII", DialNumerals.roman(12)); assertEquals("I", DialNumerals.roman(0)) }
    @Test fun dialArtIds() {
        assertEquals("none", WidgetSettings(dialArt = "x").sanitized().dialArt)
        assertEquals("wood", WidgetSettings(dialArt = "wood").sanitized().dialArt)
        assertEquals(DialArt.values().size, DialArt.values().map { it.id }.toSet().size)
    }
}
