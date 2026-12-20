package com.clockweather.core.hebrew

import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DayBrowserTest {
    private val zone = ZoneId.of("Asia/Jerusalem")
    private fun day(d: LocalDate, he: Boolean = true, place: Boolean = true) = DayBrowser.describe(d, 31.77, 35.21, zone, true, he, true, place)
    private val friday = LocalDate.of(2026, 12, 11)

    @Test fun anyDayShowsItsShabbatTimesAndSunLine() {
        listOf(friday.minusDays(1), friday, friday.plusDays(1)).forEach { d ->
            val i = day(d)
            assertTrue(i.times.any { it.contains("🕯") && it.contains("✨") }, "$d ${i.times}")
            assertNotNull(i.sun)
        }
        assertTrue(day(friday.plusDays(1)).parsha!!.startsWith("פרשת "))
        assertTrue(day(friday).sun!!.contains("הדלקת נרות"))
        assertTrue(day(friday, he = false).sun!!.contains("Candles"))
    }

    @Test fun withoutAPlaceThereAreNoTimesButDatesAndHolidaysStay() {
        val i = day(friday, place = false)
        assertTrue(i.times.isEmpty()); assertNull(i.sun)
        assertTrue(i.hebrewDate.isNotEmpty() && i.gregorian.isNotEmpty())
    }

    @Test fun holidaysAndFastsAreListedForTheirDays() {
        val tenTevet = generateSequence(LocalDate.of(2026, 12, 1)) { it.plusDays(1) }.take(60).first { Holidays.on(it, true).any { h -> h.id == "asara_btevet" } }
        val i = day(tenTevet)
        assertTrue(i.holidays.isNotEmpty() && i.times.any { it.startsWith("⏳") }, i.toString())
        assertTrue(day(tenTevet.minusDays(1)).times.any { it.startsWith("⏳") && it.contains("מחר") })
    }

    @Test fun upcomingListsOnlyNotableDaysInOrderFromTheChosenDay() {
        val l = DayBrowser.upcoming(friday, 5, 60) { day(it) }
        assertEquals(5, l.size)
        assertTrue(l.all { it.notable } && l.zipWithNext().all { (a, b) -> a.date < b.date })
        assertEquals(friday, l.first().date)
    }

    @Test fun shiftIsClampedToTheSupportedYears() {
        assertEquals(friday.plusDays(7), DayBrowser.shift(friday, 7))
        assertEquals(1900, DayBrowser.shift(LocalDate.of(1900, 1, 2), -400).year)
        assertEquals(2200, DayBrowser.shift(LocalDate.of(2200, 12, 30), 400).year)
    }
}
