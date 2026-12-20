package com.clockweather.core.sun

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Our offline sun maths against Hebcal's zmanim API (fetched by the api-probe workflow on 2026-12-20), and the owner's fast times for Petah Tikva. */
class ZmanimReferenceTest {
    private class Ref(val place: String, val lat: Double, val lon: Double, val tz: String, val date: String, val dawn161: String, val sunrise: String, val sunset: String, val tzeit85: String)

    private val refs = listOf(
        Ref("Petah Tikva", 32.0840, 34.8878, "Asia/Jerusalem", "2026-12-20", "05:18", "06:36", "16:39", "17:19"),
        Ref("Petah Tikva", 32.0840, 34.8878, "Asia/Jerusalem", "2026-06-21", "04:06", "05:35", "19:50", "20:32"),
        Ref("Petah Tikva", 32.0840, 34.8878, "Asia/Jerusalem", "2027-03-20", "04:32", "05:45", "17:52", "18:28"),
        Ref("Petah Tikva", 32.0840, 34.8878, "Asia/Jerusalem", "2027-09-23", "05:16", "06:29", "18:36", "19:13"),
        Ref("Jerusalem", 31.7683, 35.2137, "Asia/Jerusalem", "2026-12-20", "05:17", "06:34", "16:39", "17:19"),
        Ref("Jerusalem", 31.7683, 35.2137, "Asia/Jerusalem", "2026-06-21", "04:06", "05:34", "19:48", "20:30"),
        Ref("Eilat", 29.5577, 34.9519, "Asia/Jerusalem", "2026-12-20", "05:14", "06:30", "16:45", "17:24"),
        Ref("Haifa", 32.7940, 34.9896, "Asia/Jerusalem", "2026-12-20", "05:19", "06:38", "16:37", "17:18"),
        Ref("Haifa", 32.7940, 34.9896, "Asia/Jerusalem", "2026-06-21", "04:03", "05:32", "19:51", "20:34"),
        Ref("New York", 40.7128, -74.0060, "America/New_York", "2026-12-20", "05:48", "07:16", "16:31", "17:17"),
        Ref("New York", 40.7128, -74.0060, "America/New_York", "2026-06-21", "03:36", "05:25", "20:31", "21:21"),
        Ref("London", 51.5072, -0.1276, "Europe/London", "2026-12-20", "06:12", "08:03", "15:53", "16:52"),
        Ref("Sydney", -33.8688, 151.2093, "Australia/Sydney", "2026-12-20", "04:09", "05:40", "20:05", "20:49"),
        Ref("Sydney", -33.8688, 151.2093, "Australia/Sydney", "2026-06-21", "05:40", "07:00", "16:54", "17:35"),
    )

    private fun min(s: String) = LocalTime.parse(s).toSecondOfDay() / 60
    private fun min(t: LocalTime?) = t!!.toSecondOfDay() / 60

    @Test fun sunriseSunsetDawnAndNightfallMatchHebcalWithinTwoMinutes() {
        for (r in refs) {
            val d = LocalDate.parse(r.date); val z = ZoneId.of(r.tz)
            val sun = SunTimes.compute(d, r.lat, r.lon, z)!!
            val ctx = "${r.place} ${r.date}"
            assertTrue(abs(min(sun.sunrise) - min(r.sunrise)) <= 2, "$ctx sunrise ${sun.sunrise} vs ${r.sunrise}")
            assertTrue(abs(min(sun.sunset) - min(r.sunset)) <= 2, "$ctx sunset ${sun.sunset} vs ${r.sunset}")
            assertTrue(abs(min(SunTimes.morningAtDepression(d, r.lat, r.lon, z, 16.1)) - min(r.dawn161)) <= 2, "$ctx dawn")
            assertTrue(abs(min(SunTimes.eveningAtDepression(d, r.lat, r.lon, z, Zmanim.NIGHTFALL_DEGREES)) - min(r.tzeit85)) <= 2, "$ctx nightfall")
        }
    }

    @Test fun fastTimesInPetahTikvaMatchTheOwnersCalendar() {
        val d = LocalDate.of(2026, 12, 20); val z = ZoneId.of("Asia/Jerusalem")
        assertEquals(LocalTime.of(5, 24), ShabbatTimes.fastStart(d, 32.0840, 34.8878, z))
        assertEquals(LocalTime.of(16, 58), ShabbatTimes.fastEnd(d, 32.0840, 34.8878, z))
    }
}
