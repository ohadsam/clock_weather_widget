package com.clockweather.core.music

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MusicBannerTest {
    @Test fun songShowsTitleArtistAndNext() {
        val l = MusicBanner.lines(MusicNow("Yerushalayim", "Shuli", nextTitle = "Hallelujah", playing = true))!!
        assertEquals("Yerushalayim · Shuli", l.now)
        assertEquals("Hallelujah", l.next)
        assertTrue(l.playing && l.canNext && !l.radio)
    }

    @Test fun radioNeverShowsNextOrSkip() {
        val l = MusicBanner.lines(MusicNow("Kan Gimel", "ignored", nextTitle = "x", radio = true, playing = true))!!
        assertEquals("Kan Gimel", l.now)
        assertNull(l.next)
        assertFalse(l.canNext)
    }

    @Test fun lastSongHasNoSkip() {
        val l = MusicBanner.lines(MusicNow("A", nextTitle = null))!!
        assertNull(l.next); assertFalse(l.canNext)
    }

    @Test fun emptyOrMissingMeansNoBanner() {
        assertNull(MusicBanner.lines(null))
        assertNull(MusicBanner.lines(MusicNow("  ‏ \n")))
        assertFalse(MusicBanner.visible(true, null))
    }

    @Test fun hideSettingWins() {
        assertFalse(MusicBanner.visible(false, MusicNow("A")))
        assertTrue(MusicBanner.visible(true, MusicNow("A")))
    }

    @Test fun externalTextIsCleanedAndClamped() {
        val l = MusicBanner.lines(MusicNow("a‮b\nc" + "x".repeat(200), nextTitle = "\u0000"))!!
        assertFalse(l.now.any { it == '‮' || it == '\n' })
        assertTrue(l.now.length <= MusicBanner.MAX_TITLE)
        assertNull(l.next)
    }

    @Test fun clipAddsEllipsis() {
        assertEquals("abc", MusicBanner.clip("abc", 5))
        assertEquals("abc…", MusicBanner.clip("abcdefgh", 4))
        assertEquals("", MusicBanner.clip("abc", 0))
    }

    @Test fun noMusicAppMeansNoBannerAndNoFailure() {
        assertNull(MusicBanner.lines(null))
        assertFalse(MusicBanner.visible(true, null)) // OS Music not installed or nothing playing: the widget just has no banner
        assertFalse(MusicBanner.visible(false, MusicNow("Song")))
    }
}
