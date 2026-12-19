package com.clockweather.core.hebrew

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JewishEventsTest {
    private val from = LocalDate.of(2026, 12, 9)

    @Test fun listsEventsInDateOrderWithoutShabbat() {
        val e = JewishEvents.upcoming(from, true, 60, 12)
        assertTrue(e.isNotEmpty())
        assertEquals(e.sortedBy { it.date }.map { it.date }, e.map { it.date })
        assertTrue(e.none { it.holiday.kind == HolidayKind.SHABBAT })
    }
    @Test fun multiDayHolidayIsListedOnce() {
        val e = JewishEvents.upcoming(LocalDate.of(2026, 12, 1), true, 60, 30)
        assertEquals(1, e.count { it.holiday.id == "hanukkah" })
    }
    @Test fun roshChodeshShowsUp() {
        assertTrue(JewishEvents.upcoming(from, true, 60, 20).any { it.holiday.id == "rosh_chodesh" })
    }
    @Test fun daysUntilAndWording() {
        val e = JewishEvents.upcoming(from, true, 60, 3)
        assertTrue(e.all { it.daysUntil >= 0 })
        assertEquals("מחר", JewishEvents.when_(1, true)); assertEquals("in 3 days", JewishEvents.when_(3, false)); assertEquals("היום", JewishEvents.when_(0, true))
    }
    @Test fun kindFilter() {
        val e = JewishEvents.upcoming(from, true, 120, 20, setOf(HolidayKind.FAST))
        assertTrue(e.isNotEmpty() && e.all { it.holiday.kind == HolidayKind.FAST })
    }
    @Test fun maxIsRespected() { assertEquals(2, JewishEvents.upcoming(from, true, 200, 2).size) }
}
