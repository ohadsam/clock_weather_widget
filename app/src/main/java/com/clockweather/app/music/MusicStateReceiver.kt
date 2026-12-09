package com.clockweather.app.music

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.clockweather.app.widget.ClockWidgetProvider

/**
 * SoundLikeIt's "something changed" poke (carries no data; the song is read through the session). Exported, but SoundLikeIt sends it with its
 * permission and this receiver requires that permission of the sender, so only the music app can trigger a redraw.
 */
class MusicStateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "com.ohadsam.osmusic.action.STATE_CHANGED") ClockWidgetProvider.updateAll(context)
    }
}
