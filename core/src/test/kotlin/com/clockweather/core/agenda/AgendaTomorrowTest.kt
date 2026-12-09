package com.clockweather.core.agenda

import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AgendaTomorrowTest {
    private val zone = ZoneId.of("UTC")
    private val now = Instant.parse("2026-12-09T19:00:00Z")
    private fun ev(id: Long, t: String, start: String, allDay: Boolean = false) =
        AgendaEvent(id, t, Instant.parse(start).toEpochMilli(), Instant.parse(start).toEpochMilli() + 3_600_000L, allDay)

    @Test fun timedEventBeatsAllDayAndEarlierBeatsLater() {
        val list = listOf(ev(1, "Late", "2026-12-10T15:00:00Z"), ev(2, "Day", "2026-12-10T00:00:00Z", true), ev(3, "Early", "2026-12-10T08:30:00Z"), ev(4, "Today", "2026-12-09T20:00:00Z"))
        assertEquals("Early", Agenda.tomorrowFirst(list, now, zone)?.title)
    }

    @Test fun nothingTomorrowIsNull() = assertNull(Agenda.tomorrowFirst(listOf(ev(1, "Today", "2026-12-09T20:00:00Z")), now, zone))
}
