package com.clockweather.core.parking

import com.clockweather.core.text.Untrusted
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import java.time.Instant

/** One vehicle that is parked right now, as the FindMyCar app reports it. */
data class ParkedVehicle(val name: String, val icon: String, val address: String, val lat: Double?, val lng: Double?, val sinceMs: Long?)

/** Pure rules for the "parked vehicles" card: reading the provider's JSON safely and writing the one-line text. */
object ParkedVehicles {
    const val MAX = 8
    private val json = Json { ignoreUnknownKeys = true; isLenient = false }

    /** Never throws. Text comes from another app, so it is cleaned and clamped like every other external string. */
    fun parse(body: String?): List<ParkedVehicle> {
        if (body.isNullOrBlank() || body.length > 64 * 1024) return emptyList()
        val arr: JsonArray = runCatching { json.parseToJsonElement(body).jsonArray }.getOrNull() ?: return emptyList()
        return arr.mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            val name = Untrusted.clean(o.str("name") ?: "", 30).ifEmpty { return@mapNotNull null }
            val lat = (o["lat"] as? JsonPrimitive)?.doubleOrNull?.takeIf { it in -90.0..90.0 }
            val lng = (o["lng"] as? JsonPrimitive)?.doubleOrNull?.takeIf { it in -180.0..180.0 }
            val since = o.str("timestamp")?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() }
            val both = lat != null && lng != null
            ParkedVehicle(name, Untrusted.clean(o.str("icon") ?: "", 4).ifEmpty { "🚗" }, Untrusted.clean(o.str("address") ?: "", 120),
                if (both) lat else null, if (both) lng else null, since)
        }.take(MAX)
    }

    /** `🚙 Name`; the address (or coordinates when the app has none yet) goes on the next line. */
    fun title(v: ParkedVehicle): String = "${v.icon} ${v.name}"

    fun where(v: ParkedVehicle, hebrew: Boolean): String = when {
        v.address.isNotEmpty() -> v.address
        v.lat != null && v.lng != null -> "%.5f, %.5f".format(java.util.Locale.ENGLISH, v.lat, v.lng)
        else -> if (hebrew) "המיקום נשמר" else "Location saved"
    }

    /** "25 min ago" / "לפני 25 דק׳"; empty when unknown. */
    fun age(v: ParkedVehicle, nowMs: Long, hebrew: Boolean): String {
        val since = v.sinceMs ?: return ""
        val min = ((nowMs - since) / 60_000L).coerceAtLeast(0)
        return when {
            min < 1 -> if (hebrew) "עכשיו" else "just now"
            min < 60 -> if (hebrew) "לפני $min דק׳" else "$min min ago"
            min < 24 * 60 -> if (hebrew) "לפני ${min / 60} ש׳" else "${min / 60} h ago"
            else -> if (hebrew) "לפני ${min / 1440} ימים" else "${min / 1440} d ago"
        }
    }

    private fun JsonObject.str(k: String): String? = (this[k] as? JsonPrimitive)?.contentOrNull
}
