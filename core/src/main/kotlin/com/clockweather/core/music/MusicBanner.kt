package com.clockweather.core.music

import com.clockweather.core.text.Untrusted

/** What the widget knows about the music app right now. Plain data: the app layer fills it from the media session. */
data class MusicNow(
    val title: String,
    val artist: String = "",
    /** Title of the following song; null when unknown or when this is a live radio broadcast. */
    val nextTitle: String? = null,
    val playing: Boolean = false,
    val radio: Boolean = false,
    val canNext: Boolean = true,
)

/** The two short lines the banner shows. [next] is null for radio and when nothing follows. */
data class BannerLines(val now: String, val next: String?, val playing: Boolean, val radio: Boolean, val canNext: Boolean)

/**
 * Pure rules for the music banner (no Android): which app counts, how external text is cleaned and shortened.
 * The title text comes from another app, so it is treated as untrusted (no control or bidi characters, clamped).
 */
object MusicBanner {
    /** The only player the banner follows (the owner's OS Music app). */
    const val OS_MUSIC_PACKAGE = "com.ohadsam.osmusic"
    const val MAX_TITLE = 60

    fun lines(raw: MusicNow?): BannerLines? {
        if (raw == null) return null
        val title = Untrusted.clean(raw.title, MAX_TITLE)
        if (title.isEmpty()) return null
        val artist = Untrusted.clean(raw.artist, MAX_TITLE)
        val now = if (artist.isEmpty() || raw.radio) title else "$title · $artist"
        val next = if (raw.radio) null else raw.nextTitle?.let { Untrusted.clean(it, MAX_TITLE) }?.takeIf { it.isNotEmpty() }
        return BannerLines(now, next, raw.playing, raw.radio, raw.canNext && !raw.radio && next != null)
    }

    /** True when the banner should be planned: the user allows it and the music app has something loaded. */
    fun visible(showMusic: Boolean, now: MusicNow?): Boolean = showMusic && lines(now) != null

    /** Fits [text] into [maxChars] with an ellipsis (the renderer measures pixels; this is the cheap pre-cut). */
    fun clip(text: String, maxChars: Int): String =
        if (text.length <= maxChars || maxChars < 2) text.take(maxChars.coerceAtLeast(0)) else text.take(maxChars - 1).trimEnd() + "…"
}
