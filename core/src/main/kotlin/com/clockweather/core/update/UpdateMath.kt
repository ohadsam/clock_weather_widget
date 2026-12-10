package com.clockweather.core.update

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

/** What `version.json` on the GitHub release `latest` says about the newest build. */
data class RemoteVersion(val versionName: String, val versionCode: Int, val sha256: String, val apkUrl: String, val notes: String)

/**
 * Rules of the in-app updater, as pure functions: where updates may come from, how the release manifest is read and checked,
 * and when a build counts as newer. The network, the download and the installer live in :app.
 */
object UpdateMath {
    const val RELEASE_PAGE = "https://github.com/ohadsam/clock_weather_widget/releases/tag/latest"
    const val VERSION_URL = "https://github.com/ohadsam/clock_weather_widget/releases/download/latest/version.json"
    const val DEFAULT_APK_URL = "https://github.com/ohadsam/clock_weather_widget/releases/download/latest/ClockWise.apk"
    const val MAX_MANIFEST_BYTES = 16 * 1024
    const val MAX_APK_BYTES = 150L * 1024 * 1024

    const val MAX_URL_LENGTH = 2048
    private val ALLOWED_HOST_SUFFIXES = listOf("github.com", "githubusercontent.com")
    private val json = Json { ignoreUnknownKeys = true; isLenient = false }
    private val HEX64 = Regex("^[0-9a-fA-F]{64}$")

    /** HTTPS only, no credentials in the URL, host is github.com or *.githubusercontent.com (redirects of release downloads). */
    fun validUrl(url: String): Boolean {
        // GitHub release downloads redirect to a signed URL of about 500-700 characters, so the limit is generous
        if (url.length > MAX_URL_LENGTH || !url.startsWith("https://")) return false
        val rest = url.removePrefix("https://")
        val host = rest.substringBefore('/').substringBefore('?')
        if (host.isEmpty() || '@' in host || ':' in host || ' ' in host) return false
        return ALLOWED_HOST_SUFFIXES.any { host == it || host.endsWith(".$it") }
    }

    /** Null for anything that is not a complete, plausible manifest (never throws). */
    fun parse(body: String): RemoteVersion? {
        if (body.length > MAX_MANIFEST_BYTES) return null
        val o = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull() ?: return null
        val name = o.str("versionName")?.takeIf { it.length in 1..30 && it.all { c -> c.isLetterOrDigit() || c in ".-+_" } } ?: return null
        val code = (o["versionCode"] as? JsonPrimitive)?.intOrNull?.takeIf { it in 1..2_000_000_000 } ?: return null
        val sha = o.str("sha256")?.takeIf { HEX64.matches(it) }?.lowercase() ?: return null
        val apk = o.str("apk")?.takeIf { validUrl(it) } ?: DEFAULT_APK_URL
        val notes = com.clockweather.core.text.Untrusted.clean(o.str("notes") ?: "", 400)
        return RemoteVersion(name, code, sha, apk, notes)
    }

    fun isNewer(installedCode: Long, remoteCode: Int): Boolean = remoteCode.toLong() > installedCode

    fun sha256Matches(expectedHex: String, actualHex: String): Boolean = expectedHex.equals(actualHex, ignoreCase = true) && HEX64.matches(actualHex)

    private fun JsonObject.str(k: String): String? = (this[k] as? JsonPrimitive)?.contentOrNull
}

/** The text offered when the user shares the app. */
object ShareText {
    fun message(hebrew: Boolean, url: String = UpdateMath.RELEASE_PAGE): String =
        if (hebrew) "ClockWise – ווידג׳ט שעון ומזג אוויר יפהפה: כרטיסים מתהפכים, שעון כיס זהב, תאריך עברי וחגים, שעון מעורר ויומן.\nהורדה והתקנה: $url"
        else "ClockWise – a beautiful clock and weather widget: flip cards, a golden pocket watch, Hebrew date and holidays, alarm and calendar.\nDownload and install: $url"
}

/** The owner's other apps that can be downloaded from inside ClockWise (the same files the store "OS APPs & Downs" links to). */
data class OurApp(val id: String, val pkg: String, val he: String, val en: String, val hint: String, val apkUrl: String, val shaUrl: String?, val pageUrl: String)

object OurApps {
    val ALL: List<OurApp> = listOf(
        OurApp("special-events", "com.ohadsam.specialevents", "PresentSimple – אירועים מיוחדים", "PresentSimple – special events",
            "Birthdays, anniversaries, memorials",
            "https://github.com/ohadsam/special_events/releases/download/latest/SpecialEvents.apk",
            "https://github.com/ohadsam/special_events/releases/download/latest/SpecialEvents.apk.sha256",
            "https://github.com/ohadsam/special_events/releases/tag/latest"),
        OurApp("find-my-car", "com.ohadsam.findmycar", "FindMyCar – איפה החניתי", "FindMyCar – where I parked",
            "Parking spots of your vehicles",
            "https://github.com/ohadsam/find_my_car/releases/latest/download/FindMyCar.apk",
            null,
            "https://github.com/ohadsam/find_my_car/releases/latest"),
        OurApp("os-music", "com.ohadsam.osmusic", "SoundLikeIt – שירים ורדיו", "SoundLikeIt – songs and radio",
            "Radio, YouTube songs, library",
            "https://github.com/ohadsam/os_music/releases/latest/download/os-music.apk",
            "https://github.com/ohadsam/os_music/releases/latest/download/os-music.apk.sha256",
            "https://github.com/ohadsam/os_music/releases/latest"),
    )

    fun byId(id: String): OurApp? = ALL.firstOrNull { it.id == id }

    /** The first 64-hex word of a `.sha256` file (`<hash>  <name>`), lower-cased; null when the file is not one. */
    fun parseSha(body: String): String? = body.trim().split(Regex("\\s+")).firstOrNull()?.takeIf { Regex("^[0-9a-fA-F]{64}$").matches(it) }?.lowercase()
}
