package com.clockweather.core.parking

/** "You have been parked for N hours" rule: pure. One reminder per parking (identified by its start time), only when the owner chose hours > 0. */
object ParkedReminder {
    fun due(v: ParkedVehicle, nowMs: Long, hours: Int, lastRemindedSinceMs: Long?): Boolean {
        val since = v.sinceMs ?: return false
        if (hours <= 0 || lastRemindedSinceMs == since) return false
        return nowMs - since >= hours * 3_600_000L
    }

    /** `geo:` link that any maps / navigation app (Google Maps, Waze) can open; null without coordinates. */
    fun geoUri(v: ParkedVehicle): String? {
        val lat = v.lat ?: return null; val lng = v.lng ?: return null
        return "geo:%.6f,%.6f?q=%.6f,%.6f".format(java.util.Locale.ENGLISH, lat, lng, lat, lng)
    }
}
