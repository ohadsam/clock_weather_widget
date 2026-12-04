package com.clockweather.app.music

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Exists only so Android can grant "Notification access", which is what lets the app see the music app's media session.
 * It never reads or stores any notification (the callbacks stay empty); it just starts/stops [MusicWatcher].
 */
class MusicListenerService : NotificationListenerService() {
    override fun onListenerConnected() { MusicWatcher.start(this) }
    override fun onListenerDisconnected() { MusicWatcher.stop(this) }
    override fun onNotificationPosted(sbn: StatusBarNotification?) = Unit
    override fun onNotificationRemoved(sbn: StatusBarNotification?) = Unit
}
