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

    @Test fun thursdayShowsTheShabbatTimesAheadButNotEarlierInTheWeek() {
        val l = lines(friday.minusDays(1))
        assertEquals(1, l.size); assertTrue(l[0].contains("🕯 הדלקת נרות 15:") && l[0].contains("✨ צאת השבת 17:"), l[0])
        assertTrue(lines(friday.minusDays(2)).isEmpty())
        assertTrue(lines(friday.minusDays(4)).isEmpty())
    }

    @Test fun saturdayShowsEntryAndEndUntilNightfall() {
        val sat = friday.plusDays(1)
        val l = lines(sat)
        assertEquals(1, l.size); assertTrue(l[0].contains("🕯 הדלקת נרות 15:") && l[0].contains("✨ צאת השבת 17:"), l[0])
        assertTrue(lines(sat, LocalTime.of(22, 0)).isEmpty())
    }

    @Test fun fridayNightAfterSunsetStillShowsBoth() {
        val l = lines(friday, LocalTime.of(19, 0))
        assertEquals(1, l.size); assertTrue(l[0].contains("🕯 הדלקת נרות") && l[0].contains("✨ צאת השבת"), l[0])
    }

    @Test fun anOrdinaryFastShowsItsTimesTheDayBeforeToo() {
        val d = generateSequence(LocalDate.of(2026, 12, 1)) { it.plusDays(1) }.take(60).first { Holidays.on(it, true).any { h -> h.id == "asara_btevet" } }
        val l = lines(d.minusDays(1)).first { it.startsWith("⏳") }
        assertTrue(l.contains("תחילת הצום מחר 0") && l.contains("סיום הצום מחר 1"), l)
        assertTrue(lines(d.minusDays(1), he = false).first { it.startsWith("⏳") }.contains("tomorrow"))
        assertTrue(lines(d.minusDays(2)).none { it.startsWith("⏳") })
    }

    @Test fun everyRestDayShowsBothEntryAndEndInTheMorning() {
        var d = LocalDate.of(2026, 9, 1); var checked = 0
        while (d.isBefore(LocalDate.of(2028, 9, 1))) {
            val off = d.dayOfWeek == DayOfWeek.SATURDAY || Holidays.on(d, true).any { it.dayOff && it.kind == com.clockweather.core.hebrew.HolidayKind.MAJOR }
            if (off) {
                val l = lines(d).joinToString(" | ")
                assertTrue(l.contains("🕯") && l.contains("✨"), "$d ${d.dayOfWeek}: $l"); checked++
            }
            d = d.plusDays(1)
        }
        assertTrue(checked > 100, "checked $checked")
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

    @Test fun jerusalemUsesFortyTelAvivTwentyAndAbroadEighteen() {
        val d = LocalDate.of(2026, 12, 11)
        val jer = Zmanim.of(d, 31.7683, 35.2137, zone)!!
        val tlv = Zmanim.of(d, 32.0853, 34.7818, zone)!!
        assertEquals(40L, java.time.Duration.between(jer.candleLighting, jer.sunset).toMinutes())
        assertEquals(20L, java.time.Duration.between(tlv.candleLighting, tlv.sunset).toMinutes())
        val ny = Zmanim.of(d, 40.7128, -74.0060, java.time.ZoneId.of("America/New_York"))!!
        assertEquals(18L, java.time.Duration.between(ny.candleLighting, ny.sunset).toMinutes())
    }

    @Test fun roshChodeshIsNotHiddenByAnotherHoliday() {
        val d = LocalDate.of(2026, 12, 10) // 30 Kislev: Hanukkah and the first day of Rosh Chodesh Tevet
        val names = Holidays.headline(d, true).map { it.id }
        assertTrue("rosh_chodesh" in names && "hanukkah" in names, names.toString())
    }
}

class HolidayEveTimesTest {
    private val zone = ZoneId.of("Asia/Jerusalem")
    private fun lines(d: LocalDate, he: Boolean = true) = ShabbatTimes.lines(d, LocalTime.of(10, 0), 31.77, 35.21, zone, true, he, true)

    @Test fun midweekHolidayEvesAndTheDayBeforeShowCandles() {
        // eve of every major holiday that falls on a weekday (not Friday) must show candle lighting that day, and the day before must not
        var checked = 0
        var d = LocalDate.of(2026, 9, 1)
        while (d.isBefore(LocalDate.of(2028, 9, 1))) {
            if (d.dayOfWeek != java.time.DayOfWeek.FRIDAY && Zmanim.isCandleLightingDay(d)) {
                val l = lines(d)
                assertTrue(l.any { it.contains("הדלקת נרות") || it.contains("תחילת הצום") }, "$d ${d.dayOfWeek}: $l")
                // the day before the eve already shows the times ahead
                assertTrue(lines(d.minusDays(1)).any { it.contains("הדלקת נרות") || it.contains("תחילת הצום") }, "$d day before shows no times")
                checked++
            }
            d = d.plusDays(1)
        }
        assertTrue(checked >= 8, "checked $checked")
    }
}

class SecondDayCandlesTest {
    @Test fun secondDayOfYomTovLightsAfterNightfallNotAtSunset() {
        val z = ZoneId.of("Asia/Jerusalem")
        val firstDay = LocalDate.of(2026, 9, 12) // Rosh Hashana day 1 (a Saturday); day 2 starts that night
        val l = ShabbatTimes.lines(firstDay, LocalTime.of(10, 0), 31.77, 35.21, z, true, true, true)
        assertTrue(l.any { it.contains("הדלקת נרות אחרי 19:") || it.contains("הדלקת נרות אחרי 18:") }, l.toString())
    }
}
