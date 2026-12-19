package com.clockweather.app.data

import android.app.AlarmManager
import android.content.Context
import com.clockweather.core.alarm.NextAlarm

/** The system's next alarm (every alarm app that uses AlarmManager.setAlarmClock, such as SmartRing, shows up here). */
object AlarmSource {
    /** [ignored]: packages whose alarm is skipped (Settings -> Alarm -> "Ignore this app"). */
    fun next(ctx: Context, ignored: List<String> = emptyList(), hidePhantom: Boolean = true): NextAlarm? {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return null
        val info = am.nextAlarmClock ?: return null
        // an alarm set for exactly 00:00:00 is almost always a leftover registered by some app, not an alarm anyone set
        if (hidePhantom && java.time.Instant.ofEpochMilli(info.triggerTime).atZone(java.time.ZoneId.systemDefault()).toLocalTime() == java.time.LocalTime.MIDNIGHT) return null
        val alarm = NextAlarm(info.triggerTime, info.showIntent?.creatorPackage)
        return if (com.clockweather.core.alarm.AlarmIndicator.ignored(alarm, ignored)) null else alarm
    }

    /** The system's next alarm whatever the filters say, for the "what do I see" diagnostic row in Settings. */
    fun raw(ctx: Context): NextAlarm? = next(ctx, hidePhantom = false)

    /** Alarm apps worth offering by name in Settings (package, label resource handled by the UI). */
    const val SMARTRING = "com.smartring.app"
    val KNOWN_PACKAGES = listOf(SMARTRING, "com.google.android.deskclock", "com.sec.android.app.clockpackage")
}
