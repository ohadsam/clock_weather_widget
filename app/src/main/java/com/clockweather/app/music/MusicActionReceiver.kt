package com.clockweather.app.music

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Receives the banner's play/pause and next taps (not exported: only the widget's own PendingIntents reach it). */
class MusicActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val a = intent.action
        if (a == MusicWatcher.ACTION_PLAY_PAUSE || a == MusicWatcher.ACTION_NEXT) MusicWatcher.act(context, a)
    }
}
