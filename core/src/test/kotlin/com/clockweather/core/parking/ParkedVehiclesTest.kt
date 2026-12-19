package com.clockweather.core.parking

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ParkedVehiclesTest {
    private val body = """[{"id":"a","name":"Mazda","icon":"🚙","address":"Herzl 5, Haifa","lat":32.8,"lng":34.99,"timestamp":"2026-12-09T10:00:00Z"},
        {"name":"","address":"x"},{"name":"Bike","lat":999,"lng":1}]"""

    @Test fun parsesVehiclesAndDropsNamelessOnes() {
        val v = ParkedVehicles.parse(body)
        assertEquals(2, v.size)
        assertEquals("Mazda", v[0].name); assertEquals("Herzl 5, Haifa", v[0].address); assertEquals(32.8, v[0].lat)
    }
    @Test fun badCoordinatesAreDroppedNotTrusted() { assertEquals(null, ParkedVehicles.parse(body)[1].lat) }
    @Test fun garbageNeverThrows() {
        assertTrue(ParkedVehicles.parse("not json").isEmpty()); assertTrue(ParkedVehicles.parse(null).isEmpty()); assertTrue(ParkedVehicles.parse("{}").isEmpty())
        assertTrue(ParkedVehicles.parse("x".repeat(70_000)).isEmpty())
    }
    @Test fun whereFallsBackToCoordinatesThenToAPlainSentence() {
        val v = ParkedVehicles.parse(body)
        assertEquals("Herzl 5, Haifa", ParkedVehicles.where(v[0], false))
        assertEquals("Location saved", ParkedVehicles.where(ParkedVehicle("x", "🚗", "", null, null, null), false))
        assertEquals("32.80000, 34.99000", ParkedVehicles.where(v[0].copy(address = ""), false))
    }
    @Test fun ageText() {
        val t = 1_000_000_000_000L
        assertEquals("25 min ago", ParkedVehicles.age(ParkedVehicle("a", "", "", null, null, t - 25 * 60_000), t, false))
        assertEquals("לפני 3 ש׳", ParkedVehicles.age(ParkedVehicle("a", "", "", null, null, t - 190 * 60_000), t, true))
        assertEquals("", ParkedVehicles.age(ParkedVehicle("a", "", "", null, null, null), t, false))
    }
}
