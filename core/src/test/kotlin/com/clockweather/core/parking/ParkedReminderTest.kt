package com.clockweather.core.parking

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ParkedReminderTest {
    private val h = 3_600_000L
    private fun v(since: Long?) = ParkedVehicle("Car", "🚗", "", 32.1, 34.8, since)

    @Test fun dueAfterTheChosenHoursOnlyOncePerParking() {
        assertFalse(ParkedReminder.due(v(0), 3 * h - 1, 3, null))
        assertTrue(ParkedReminder.due(v(0), 3 * h, 3, null))
        assertFalse(ParkedReminder.due(v(0), 5 * h, 3, 0L))
        assertTrue(ParkedReminder.due(v(10 * h), 14 * h, 3, 0L))
    }

    @Test fun offOrUnknownStartNeverReminds() {
        assertFalse(ParkedReminder.due(v(0), 99 * h, 0, null))
        assertFalse(ParkedReminder.due(v(null), 99 * h, 3, null))
    }

    @Test fun geoUriNeedsCoordinates() {
        assertEquals("geo:32.100000,34.800000?q=32.100000,34.800000", ParkedReminder.geoUri(v(0)))
        assertNull(ParkedReminder.geoUri(ParkedVehicle("x", "🚗", "", null, null, null)))
    }
}
