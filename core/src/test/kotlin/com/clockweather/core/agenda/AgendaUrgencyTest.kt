package com.clockweather.core.agenda

import com.clockweather.core.agenda.Agenda.Urgency
import com.clockweather.core.widget.WidgetSettings
import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class AgendaUrgencyTest {
    private val zone = ZoneId.of("UTC")
    private val now = Instant.parse("2026-12-13T10:00:00Z")
    private fun ev(offsetMin: Long, allDay: Boolean = false, lenMin: Long = 600) =
        AgendaEvent(1, "x", now.toEpochMilli() + offsetMin * 60_000, now.toEpochMilli() + (offsetMin + lenMin) * 60_000, allDay)

    @Test fun yellowThenRedThenNormal() {
        assertEquals(Urgency.NONE, Agenda.urgency(ev(30), now, 15, 15))
        assertEquals(Urgency.SOON, Agenda.urgency(ev(15), now, 15, 15))
        assertEquals(Urgency.SOON, Agenda.urgency(ev(1), now, 15, 15))
        assertEquals(Urgency.DUE, Agenda.urgency(ev(0), now, 15, 15))
        assertEquals(Urgency.DUE, Agenda.urgency(ev(-15), now, 15, 15))
        assertEquals(Urgency.NONE, Agenda.urgency(ev(-16), now, 15, 15))
    }

    @Test fun zeroTurnsAColourOffAndAllDayNeverColours() {
        assertEquals(Urgency.NONE, Agenda.urgency(ev(5), now, 0, 15))
        assertEquals(Urgency.NONE, Agenda.urgency(ev(-5), now, 15, 0))
        assertEquals(Urgency.NONE, Agenda.urgency(ev(5, allDay = true), now, 15, 15))
    }

    @Test fun colours() {
        assertNull(Agenda.urgencyColor(Urgency.NONE, true))
        assertNotEquals(Agenda.urgencyColor(Urgency.SOON, true), Agenda.urgencyColor(Urgency.SOON, false))
        assertNotEquals(Agenda.urgencyColor(Urgency.SOON, true), Agenda.urgencyColor(Urgency.DUE, true))
    }

    @Test fun hiddenTwoHoursAfterStartButNotAllDay() {
        val started = ev(-121); val recent = ev(-119); val allDay = ev(-300, allDay = true, lenMin = 1440)
        assertEquals(listOf(recent.startMs), Agenda.forToday(listOf(started, recent), now, zone, true, 120).map { it.startMs })
        assertEquals(2, Agenda.forToday(listOf(started, recent), now, zone, true, 0).size)
        assertEquals(1, Agenda.forToday(listOf(allDay), now, zone, true, 120).size)
    }

    @Test fun settingsAreClamped() {
        val s = WidgetSettings(agendaWarnMin = 999, agendaNowRedMin = -3, agendaHideAfterMin = 5000).sanitized()
        assertEquals(120, s.agendaWarnMin); assertEquals(0, s.agendaNowRedMin); assertEquals(720, s.agendaHideAfterMin)
    }
}
