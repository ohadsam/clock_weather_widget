package com.clockweather.core.widget

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WidgetTest {
    private val full = WidgetSettings(showSteps = true, worldClocks = listOf(ClockZoneSetting("America/New_York", "NYC")))

    @Test fun smallWidgetKeepsOnlyTheClock() {
        val p = WidgetLayout.plan(110, 70, full)
        assertEquals(listOf(Section.CLOCK), p.sections)
    }

    @Test fun largerWidgetsAddSectionsByPriority() {
        val medium = WidgetLayout.plan(260, 150, full)
        assertTrue(Section.WEATHER_PANEL in medium)
        val large = WidgetLayout.plan(320, 360, full.copy(timerRowActive = true))
        assertTrue(large.sections.containsAll(Section.values().filter { it != Section.STRIP && it != Section.HOURLY && it != Section.TIMES && it != Section.PARKING && it != Section.MUSIC_BANNER }))
        assertFalse(Section.TIMERS in WidgetLayout.plan(320, 360, full)) // no row unless a timer is active
        assertTrue(large.clockHeightDp >= 360 * 0.42f)
        assertEquals(Section.CLOCK, large.sections.first())
    }

    @Test fun narrowWidgetNeverGetsPanelOrWorldClocks() {
        val p = WidgetLayout.plan(120, 400, full)
        assertFalse(Section.WEATHER_PANEL in p || Section.WORLD_CLOCKS in p)
    }

    @Test fun disabledSectionsAreNeverPlanned() {
        val p = WidgetLayout.plan(320, 360, WidgetSettings(showWeather = false, showAgenda = false, showAlarm = false))
        assertFalse(Section.WEATHER_PANEL in p || Section.AGENDA_BANNER in p || Section.ALARM_CHIP in p)
    }

    @Test fun tinyOrZeroSizesDoNotCrash() {
        assertEquals(listOf(Section.CLOCK), WidgetLayout.plan(0, 0, full).sections)
        val (w, h) = WidgetLayout.cardSizeDp(10, 10, 50)
        assertTrue(w >= 24 && h > w)
    }

    @Test fun cardsScaleWithUserScaleAndStayInBounds() {
        val (w100, _) = WidgetLayout.cardSizeDp(300, 200, 100)
        val (w50, _) = WidgetLayout.cardSizeDp(300, 200, 50)
        val (w150, _) = WidgetLayout.cardSizeDp(300, 200, 150)
        assertTrue(w50 < w100 && w100 <= w150 && w150 <= 146)
    }

    @Test fun sanitizeRepairsEverything() {
        val bad = WidgetSettings(
            paletteId = "nope", backgroundAlphaPct = 500, scalePct = 3, cornerRadiusDp = -4, language = "xx", alarmShowWithinHours = 999,
            agendaRotateSeconds = 0,
            places = List(9) { PlaceSetting("p$it", "Place $it", 10.0, 20.0) } + PlaceSetting("bad", "Bad", 999.0, 0.0) + PlaceSetting("p1", "dup", 1.0, 1.0),
            worldClocks = listOf(ClockZoneSetting("Mars/Base", "M"), ClockZoneSetting("Asia/Tokyo", "Tokyo"), ClockZoneSetting("Asia/Tokyo", "dup")),
            activePlaceId = "ghost", alarmPackage = "com.x\u0000;rm -rf",
        ).sanitized()
        assertEquals(Palettes.DEFAULT.id, bad.paletteId)
        assertEquals(100, bad.backgroundAlphaPct); assertEquals(50, bad.scalePct); assertEquals(0, bad.cornerRadiusDp)
        assertEquals("system", bad.language); assertEquals(168, bad.alarmShowWithinHours); assertEquals(30, bad.agendaRotateSeconds)
        assertEquals(WidgetSettings.MAX_PLACES, bad.places.size)
        assertEquals("p0", bad.activePlaceId)
        assertEquals(listOf("Asia/Tokyo"), bad.worldClocks.map { it.zoneId })
        assertEquals("com.xrm-rf".replace("-", ""), bad.alarmPackage.replace("-", ""))
    }

    @Test fun jsonRoundTripAndCorruptionFallBackToDefaults() {
        val s = WidgetSettings(clockStyle = ClockStyle.ANALOG, backgroundAlphaPct = 30, places = listOf(PlaceSetting("a", "Petah Tikva", 32.09, 34.88)))
        assertEquals(s.sanitized(), WidgetSettings.decode(WidgetSettings.encode(s)))
        assertEquals(WidgetSettings().sanitized(), WidgetSettings.decode("{not json"))
        assertEquals(WidgetSettings().sanitized(), WidgetSettings.decode(null))
        assertEquals(WidgetSettings().sanitized(), WidgetSettings.decode("x".repeat(100_000)))
        // a newer app wrote an unknown key and an unknown enum value: still loads
        assertEquals(ClockStyle.FLIP, WidgetSettings.decode("""{"clockStyle":"HOLOGRAM","future":1}""").clockStyle)
    }

    @Test fun defaultsAreTransparentAndPrivate() {
        val d = WidgetSettings()
        assertEquals(0, d.backgroundAlphaPct)
        assertFalse(d.showSteps)
        assertTrue(d.places.isEmpty())
    }

    @Test fun everyPaletteIsReadable() {
        for (p in Palettes.ALL) {
            assertTrue(Palettes.contrast(p.digit, p.cardTop) >= 4.5, "${p.id} digit/card top")
            assertTrue(Palettes.contrast(p.digit, p.cardBottom) >= 4.5, "${p.id} digit/card bottom")
            assertTrue(Palettes.contrast(p.panelText, p.panel) >= 4.5, "${p.id} panel text")
            assertTrue(Palettes.contrast(p.accent, p.panel) >= 3.0, "${p.id} accent on panel")
        }
        assertEquals(Palettes.ALL.size, Palettes.ALL.map { it.id }.toSet().size)
    }
}

class MusicSectionTest {
    private val s = WidgetSettings(musicRowActive = true)

    @Test fun bannerAppearsOnlyWhileMusicIsActive() {
        assertFalse(Section.MUSIC_BANNER in WidgetLayout.plan(320, 360, WidgetSettings()))
        assertTrue(Section.MUSIC_BANNER in WidgetLayout.plan(320, 360, s))
    }

    @Test fun hideSettingRemovesTheBanner() {
        assertFalse(Section.MUSIC_BANNER in WidgetLayout.plan(320, 360, s.copy(showMusic = false)))
    }

    @Test fun bannerIsAlwaysTheBottomRowSoItsButtonsSitAtAFixedPlace() {
        for ((w, h) in listOf(320 to 360, 300 to 200, 260 to 150)) {
            val p = WidgetLayout.plan(w, h, s.copy(timerRowActive = true))
            if (Section.MUSIC_BANNER in p) assertEquals(Section.MUSIC_BANNER, p.sections.last())
        }
        assertEquals(Section.MUSIC_BANNER, WidgetLayout.plan(300, 200, s, WidgetKind.AGENDA).sections.last())
    }

    @Test fun smallWidgetsKeepTheClockInsteadOfTheBanner() {
        assertEquals(listOf(Section.CLOCK), WidgetLayout.plan(110, 70, s).sections)
    }

    @Test fun clockOnlyAndWeatherWidgetsNeverShowIt() {
        assertFalse(Section.MUSIC_BANNER in WidgetLayout.plan(300, 300, s, WidgetKind.CLOCK))
        assertFalse(Section.MUSIC_BANNER in WidgetLayout.plan(300, 300, s, WidgetKind.WEATHER))
    }

    @Test fun clockKeepsItsShareWithTheBanner() {
        assertTrue(WidgetLayout.plan(320, 260, s).clockHeightDp >= 260 * 0.42f)
    }

    @Test fun tapRowsOfTheBannerOpenTheMusicApp() {
        val rows = TapZones.rows(WidgetLayout.plan(300, 200, s, WidgetKind.AGENDA))
        assertEquals(TapTarget.MUSIC, rows.last())
    }

    @Test fun derivedFlagIsNeverStoredAndOldSettingsShowTheBanner() {
        assertFalse(WidgetSettings.decode(WidgetSettings.encode(s)).musicRowActive)
        assertTrue(WidgetSettings.decode("{\"version\":1}").showMusic)
    }

    @Test fun theTimesRowNeverPushesOutTheFooterWithStepsAndSunTimes() {
        val s = WidgetSettings(showSteps = true, showSunTimes = true, showShabbatTimes = true, timesRowActive = true)
        for (h in 150..420 step 10) {
            val without = WidgetLayout.plan(320, h, s.copy(timesRowActive = false))
            val with = WidgetLayout.plan(320, h, s)
            if (Section.FOOTER in without) assertTrue(Section.FOOTER in with, "footer lost at height $h")
        }
    }

    @Test fun parkingRowShowsWhenAParkingIsActiveAndCanBeSwitchedOff() {
        val s = WidgetSettings()
        assertFalse(Section.PARKING in WidgetLayout.plan(320, 360, s))
        assertTrue(Section.PARKING in WidgetLayout.plan(320, 360, s.copy(parkingRowActive = true)))
        assertFalse(Section.PARKING in WidgetLayout.plan(320, 360, s.copy(parkingRowActive = true, showParkingRow = false)))
    }
}

class ColourVarietyTest {
    @Test fun morePalettesAndGradientsAreOffered() {
        assertTrue(Palettes.ALL.size >= 20, "palettes ${Palettes.ALL.size}")
        assertTrue(BackgroundGradients.ALL.size >= 10)
        assertEquals(BackgroundGradients.ALL.size, BackgroundGradients.ALL.map { it.id }.toSet().size)
        assertEquals("none", WidgetSettings(backgroundGradient = "nope").sanitized().backgroundGradient)
        assertEquals("ocean", WidgetSettings(backgroundGradient = "ocean").sanitized().backgroundGradient)
    }
}

class CardColorTest {
    @Test fun everyCardColourHasReadableDigitsAndIsSanitized() {
        for (c in CardColors.ALL) {
            assertTrue(Palettes.contrast(c.digit, c.top) >= 3.0 && Palettes.contrast(c.digit, c.bottom) >= 3.0, c.id)
        }
        assertEquals(CardColors.ALL.size, CardColors.ALL.map { it.id }.toSet().size)
        assertEquals("red", WidgetSettings(cardColor = "red").sanitized().cardColor)
        assertEquals("auto", WidgetSettings(cardColor = "nope").sanitized().cardColor)
    }
}
