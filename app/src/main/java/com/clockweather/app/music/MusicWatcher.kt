package com.clockweather.app.music

import android.content.Context
import android.content.pm.PackageManager
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import com.clockweather.core.music.MusicBanner
import com.clockweather.core.music.MusicNow

/**
 * The widget's source of "what the music app (SoundLikeIt) is playing".
 *
 * No "Notification access": Google Play Protect blocks side-loaded apps that declare a NotificationListenerService (0.6.1), and `RepoHygieneTest`
 * fails the build on it. Instead SoundLikeIt (0.65.0+) exposes a read-only provider that hands its MediaSession token to apps holding its
 * custom permission [PERMISSION] (the user allows it once in Settings -> Permissions); we build a [MediaController] from the token.
 * SoundLikeIt also pokes [MusicStateReceiver] when playback starts/stops so the widget redraws. Contract: docs/MUSIC_INTEGRATION.md.
 * Everything is best effort: no permission, no app, no session -> null and no banner.
 */
object MusicWatcher {
    const val ACTION_PLAY_PAUSE = "com.clockweather.app.music.PLAY_PAUSE"
    const val ACTION_NEXT = "com.clockweather.app.music.NEXT"
    const val PERMISSION = "com.ohadsam.osmusic.permission.READ_NOW_PLAYING"
    private val PROVIDER = Uri.parse("content://com.ohadsam.osmusic.public")

    /** Is the music app on this phone? It is optional: when it is not, the banner simply never appears and nothing here fails. */
    fun installed(ctx: Context): Boolean = runCatching { ctx.packageManager.getPackageInfo(MusicBanner.OS_MUSIC_PACKAGE, 0) }.isSuccess

    fun granted(ctx: Context): Boolean = ctx.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED

    private fun controller(ctx: Context): MediaController? {
        if (!installed(ctx) || !granted(ctx)) return null
        return runCatching {
            val token = ctx.contentResolver.call(PROVIDER, "session", null, null)?.getParcelable<MediaSession.Token>("token") ?: return null
            MediaController(ctx, token)
        }.getOrNull()
    }

    /** What the widget shows right now: null = no banner (no permission, no session, or nothing loaded). */
    fun now(ctx: Context): MusicNow? {
        val c = controller(ctx) ?: return null
        return runCatching {
            val md = c.metadata ?: return null
            val title = md.getString(android.media.MediaMetadata.METADATA_KEY_TITLE) ?: return null
            val artist = md.getString(android.media.MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
            val live = md.getLong(android.media.MediaMetadata.METADATA_KEY_DURATION) <= 0L
            val queue = c.queue.orEmpty()
            val activeId = c.playbackState?.activeQueueItemId ?: -1L
            val i = queue.indexOfFirst { it.queueId == activeId }
            val next = if (i >= 0) queue.getOrNull(i + 1)?.description?.title?.toString() else null
            MusicNow(title, artist, next, c.playbackState?.state == PlaybackState.STATE_PLAYING, live, next != null)
        }.getOrNull()
    }

    /** The banner's buttons drive the session; when that is impossible a tap opens the music app instead. */
    fun act(ctx: Context, action: String?) {
        val c = controller(ctx)
        val ok = c != null && runCatching {
            when (action) {
                ACTION_PLAY_PAUSE -> if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause() else c.transportControls.play()
                ACTION_NEXT -> c.transportControls.skipToNext()
            }
        }.isSuccess
        if (!ok) ctx.packageManager.getLaunchIntentForPackage(MusicBanner.OS_MUSIC_PACKAGE)?.let { ctx.startActivity(it.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}
