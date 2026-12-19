package com.clockweather.app.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import kotlin.concurrent.thread

/**
 * Redraws the widget the moment the owner turns the screen on or unlocks, if the last minute tick is more than a minute old, and as soon as
 * the system's next alarm changes (so a new alarm shows at once). These broadcasts cannot be declared in the manifest, so a receiver is
 * registered while this process lives; every minute tick (which revives the process) and every widget update makes sure it is registered.
 */
object ScreenWake {
    @Volatile private var registered = false

    fun ensure(context: Context) {
        if (registered) return
        synchronized(this) {
            if (registered) return
            val app = context.applicationContext
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_USER_PRESENT)
                addAction(android.app.AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)
            }
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(c: Context, i: Intent) {
                    val pending = goAsync()
                    thread(name = "clock-wake") {
                        try {
                            com.clockweather.app.data.DiagLog.log(c, "wake ${i.action?.substringAfterLast('.')} last-minute-tick=${(System.currentTimeMillis() - com.clockweather.app.data.TickState.last(c)) / 1000}s ago")
                            if (i.action == android.app.AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED) ClockWidgetProvider.updateAll(c.applicationContext)
                            else ClockWidgetProvider.repair(c.applicationContext, onlyIfStale = true, staleMs = 65_000L)
                        } catch (t: Throwable) { com.clockweather.app.data.DiagLog.error(c, "wake", t) } finally { pending.finish() }
                    }
                }
            }
            runCatching {
                // system broadcasts: no export flag is needed below API 33, and RECEIVER_NOT_EXPORTED would block them on 33+
                if (Build.VERSION.SDK_INT >= 33) app.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED) else app.registerReceiver(receiver, filter)
                registered = true
                com.clockweather.app.data.DiagLog.log(app, "screen-wake receiver registered")
            }.onFailure { com.clockweather.app.data.DiagLog.error(app, "register wake receiver", it) }
        }
    }
}
