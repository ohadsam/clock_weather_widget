package com.clockweather.app.music

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import com.clockweather.app.widget.ClockWidgetProvider
import com.clockweather.core.music.MusicBanner
import com.clockweather.core.music.MusicNow
import kotlin.concurrent.thread

/**
 * Follows the owner's music app (OS Music) through the system media sessions and keeps the latest "now playing" in memory
 * for the widget. Needs the user-granted Notification Access (the only way an app may read other apps' sessions).
 * Reads titles only; the one thing it changes is play/pause/next, on the user's tap. Nothing leaves the device.
 */
object MusicWatcher {
    const val ACTION_PLAY_PAUSE = "com.clockweather.app.music.PLAY_PAUSE"
    const val ACTION_NEXT = "com.clockweather.app.music.NEXT"

    private val main = Handler(Looper.getMainLooper())
    @Volatile private var current: MusicNow? = null
    private var controller: MediaController? = null
    private var sessionsListener: MediaSessionManager.OnActiveSessionsChangedListener? = null
    private var appContext: Context? = null
    private val push = Runnable { appContext?.let { c -> thread(name = "music-push") { ClockWidgetProvider.updateAll(c) } } }

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onQueueChanged(queue: MutableList<MediaSession.QueueItem>?) = publish()
        override fun onSessionDestroyed() { setController(null) }
    }

    /** Is OS Music on this phone? It is optional: when it is not, the banner simply never appears and nothing here fails. */
    fun installed(ctx: Context): Boolean = runCatching { ctx.packageManager.getPackageInfo(MusicBanner.OS_MUSIC_PACKAGE, 0) }.isSuccess

    /** What the widget shows right now (null = the music app is not active or access is not granted). */
    fun now(): MusicNow? = current

    /** Called by the listener service once Android connects it (main thread). */
    fun start(ctx: Context) {
        val app = ctx.applicationContext
        appContext = app
        val mgr = app.getSystemService(MediaSessionManager::class.java) ?: return
        val cn = ComponentName(app, MusicListenerService::class.java)
        runCatching {
            if (sessionsListener == null) {
                val l = MediaSessionManager.OnActiveSessionsChangedListener { pick(it) }
                mgr.addOnActiveSessionsChangedListener(l, cn, main)
                sessionsListener = l
            }
            pick(mgr.getActiveSessions(cn))
        }.onFailure { setController(null) } // access revoked: behave as "no music"
    }

    fun stop(ctx: Context) {
        val mgr = ctx.applicationContext.getSystemService(MediaSessionManager::class.java)
        sessionsListener?.let { l -> runCatching { mgr?.removeOnActiveSessionsChangedListener(l) } }
        sessionsListener = null
        setController(null)
    }

    private fun pick(list: List<MediaController>?) {
        setController(list?.firstOrNull { it.packageName == MusicBanner.OS_MUSIC_PACKAGE })
    }

    private fun setController(c: MediaController?) {
        if (c?.sessionToken == controller?.sessionToken && c != null) return
        controller?.unregisterCallback(callback)
        controller = c
        c?.registerCallback(callback, main)
        publish()
    }

    private fun publish() {
        val n = read(controller)
        if (n == current) return
        current = n
        main.removeCallbacks(push)
        main.postDelayed(push, 350) // a song change fires several callbacks; redraw once
    }

    private fun read(c: MediaController?): MusicNow? {
        c ?: return null
        val st = c.playbackState ?: return null
        if (st.state == PlaybackState.STATE_NONE || st.state == PlaybackState.STATE_STOPPED) return null
        val m = c.metadata ?: return null
        val title = m.getString(MediaMetadata.METADATA_KEY_TITLE) ?: m.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: return null
        val artist = m.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: m.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST) ?: ""
        val live = m.getLong(MediaMetadata.METADATA_KEY_DURATION) <= 0L // a radio broadcast has no length
        val queue = c.queue.orEmpty()
        val at = queue.indexOfFirst { it.queueId == st.activeQueueItemId }
        val next = if (live || at < 0) null else queue.getOrNull(at + 1)?.description?.title?.toString()
        val playing = st.state == PlaybackState.STATE_PLAYING || st.state == PlaybackState.STATE_BUFFERING
        return MusicNow(title, artist, next, playing, live, canNext = !live && next != null)
    }

    /** The user tapped a banner button. */
    fun act(ctx: Context, action: String?) {
        if (controller == null) start(ctx)
        val tc = controller?.transportControls ?: return
        when (action) {
            ACTION_PLAY_PAUSE -> if (current?.playing == true) tc.pause() else tc.play()
            ACTION_NEXT -> tc.skipToNext()
        }
    }
}
