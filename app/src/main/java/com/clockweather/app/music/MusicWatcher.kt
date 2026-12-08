package com.clockweather.app.music

import android.content.Context
import com.clockweather.core.music.MusicBanner
import com.clockweather.core.music.MusicNow

/**
 * The widget's source of "what the music app is playing".
 *
 * 0.6.1: there is NO live source in this build. The 0.5.x source needed Android's "Notification access" (a NotificationListenerService), and Google Play
 * Protect blocks the install of any side-loaded app that declares one ("App blocked to protect the device ... sensitive personal information"), so
 * it was removed. The banner pipeline (core rules, planner, renderer, hide switch) stays and is tested; it shows when [now] returns a song.
 * A permission-free source is planned: SoundLikeIt publishing its own state (see docs/ARCHITECTURE.md, "Music banner").
 * Never add a NotificationListenerService, accessibility service or SMS permission to this app: `RepoHygieneTest` fails the build on them.
 */
object MusicWatcher {
    const val ACTION_PLAY_PAUSE = "com.clockweather.app.music.PLAY_PAUSE"
    const val ACTION_NEXT = "com.clockweather.app.music.NEXT"

    /** Is the music app on this phone? It is optional: when it is not, the banner simply never appears and nothing here fails. */
    fun installed(ctx: Context): Boolean = runCatching { ctx.packageManager.getPackageInfo(MusicBanner.OS_MUSIC_PACKAGE, 0) }.isSuccess

    /** What the widget shows right now: null = no banner (no live source in this build). */
    fun now(): MusicNow? = null

    /** The banner's buttons: without a media session there is nothing to control, so a tap opens the music app instead. */
    fun act(ctx: Context, action: String?) {
        ctx.packageManager.getLaunchIntentForPackage(MusicBanner.OS_MUSIC_PACKAGE)?.let { ctx.startActivity(it.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}
