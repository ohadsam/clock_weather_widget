package com.clockweather.core.search

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SearchTextTest {
    @Test fun ignoresCaseNiqqudAndPunctuation() {
        assertEquals("שבת שלום", SearchText.normalize("שַׁבָּת, שלום!"))
        assertTrue(SearchText.score("PARKING", "Active parkings row") > 0)
    }

    @Test fun everyWordMustMatchAndTitleHitsRankHigher() {
        assertEquals(0, SearchText.score("parking weather", "Active parkings row"))
        assertTrue(SearchText.score("חניות", "שורת החניות הפעילות") > 0)
        val inTitle = SearchText.score("hourly", "Next 6 hours row (hourly)")
        val inExtra = SearchText.score("hourly", "Weather", extra = "hourly chart")
        assertTrue(inTitle > inExtra && inExtra > 0)
        assertEquals(0, SearchText.score("   ", "anything"))
    }
}
