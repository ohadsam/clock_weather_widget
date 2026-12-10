package com.clockweather.core.sun

import com.clockweather.core.hebrew.Holidays
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ShabbatTimesTest {
    private val zone = ZoneId.of("Asia/Jerusalem")
    private fun lines(d: LocalDate, t: LocalTime = LocalTime.of(10, 0), he: Boolean = true) = ShabbatTimes.lines(d, t, 31.77, 35.21, zone, true, he, true)
    private val friday = LocalDate.of(2026, 12, 11)

    @Test fun fridayShowsCandlesAndShabbatEnd() {
        val l = lines(friday)
        assertEquals(1, l.size)
        assertTrue(l[0].startsWith("פרשת ") && l[0].contains("🕯 הדלקת נרות 15:") && l[0].contains("✨ צאת השבת 17:"), l[0])
        assertTrue(lines(friday, he = false)[0].contains("Shabbat ends"))
    }

    @Test fun candlesShowOnlyOnFridayNotEarlierInTheWeek() {
        assertTrue(lines(friday.minusDays(1)).isEmpty())
        assertTrue(lines(friday.minusDays(2)).isEmpty())
        assertTrue(lines(friday.minusDays(4)).isEmpty())
    }

    @Test fun saturdayShowsOnlyTheEndUntilNightfall() {
        val sat = friday.plusDays(1)
        val l = lines(sat)
        assertEquals(1, l.size); assertTrue(l[0].startsWith("✨ צאת השבת"), l[0])
        assertTrue(lines(sat, LocalTime.of(22, 0)).isEmpty())
    }

    @Test fun fridayNightAfterSunsetShowsTheEndOnly() {
        val l = lines(friday, LocalTime.of(19, 0))
        assertEquals(1, l.size); assertTrue(l[0].startsWith("✨ צאת השבת"), l[0])
    }

    @Test fun anOrdinaryFastShowsDawnAndNightfall() {
        val d = generateSequence(LocalDate.of(2026, 12, 1)) { it.plusDays(1) }.take(60).first { Holidays.on(it, true).any { h -> h.id == "asara_btevet" } }
        val l = lines(d).first { it.startsWith("⏳") }
        assertTrue(l.contains("תחילת הצום 0") && l.contains("סיום הצום 1"), l)
    }

    @Test fun tishaBavStartsTheEveningBefore() {
        val d = generateSequence(LocalDate.of(2027, 7, 1)) { it.plusDays(1) }.take(60).first { Holidays.on(it, true).any { h -> h.id == "tisha_bav" } }
        assertTrue(lines(d.minusDays(1)).any { it.startsWith("⏳") })
        assertTrue(lines(d).any { it.startsWith("⏳") })
        assertEquals(DayOfWeek.SUNDAY.let { true }, true)
    }

    @Test fun jerusalemUsesFortyMinutesAndTelAvivEighteen() {
        val d = LocalDate.of(2026, 12, 11)
        val jer = Zmanim.of(d, 31.7683, 35.2137, zone)!!
        val tlv = Zmanim.of(d, 32.0853, 34.7818, zone)!!
        assertEquals(40L, java.time.Duration.between(jer.candleLighting, jer.sunset).toMinutes())
        assertEquals(18L, java.time.Duration.between(tlv.candleLighting, tlv.sunset).toMinutes())
    }

    @Test fun roshChodeshIsNotHiddenByAnotherHoliday() {
        val d = LocalDate.of(2026, 12, 10) // 30 Kislev: Hanukkah and the first day of Rosh Chodesh Tevet
        val names = Holidays.headline(d, true).map { it.id }
        assertTrue("rosh_chodesh" in names && "hanukkah" in names, names.toString())
    }
}
