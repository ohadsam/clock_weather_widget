package com.clockweather.app.data

import android.app.AlarmManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract

/** Opens the apps the dashboard reads from (calendar, alarm app). Every call is safe: false when nothing on the phone can handle it. */
object SourceApps {
    fun calendarIntent(): Intent = Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build())

    fun openCalendar(ctx: Context): Boolean = start(ctx, calendarIntent())

    fun openEvent(ctx: Context, eventId: Long): Boolean =
        start(ctx, Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId)))

    /** The app that owns the next alarm (SmartRing, Clock, ...) when known, else the system's alarm list. */
    fun openAlarmApp(ctx: Context): Boolean {
        val show = (ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.nextAlarmClock?.showIntent
        if (show != null && runCatching { show.send(); true }.getOrDefault(false)) return true
        // the owner's chosen alarm app, then SmartRing (our own alarm app, which does not answer the generic "show alarms" request),
        // then whatever handles "show alarms", then any other known clock app (needs the <queries> entries in the manifest)
        val chosen = runCatching { SettingsStore.load(ctx).alarmPackage }.getOrDefault("")
        val order = (listOf(chosen, AlarmSource.SMARTRING) + AlarmSource.KNOWN_PACKAGES).filter { it.isNotEmpty() }.distinct()
        for (pkg in order.take(2)) if (launch(ctx, pkg)) return true
        if (start(ctx, Intent(AlarmClock.ACTION_SHOW_ALARMS))) return true
        return order.drop(2).any { launch(ctx, it) }
    }

    private fun launch(ctx: Context, pkg: String): Boolean = ctx.packageManager.getLaunchIntentForPackage(pkg)?.let { start(ctx, it) } == true

    /** What the widget fires for the alarm row: the owning alarm app's own "show" intent when known, else the system alarm list. */
    fun alarmPending(ctx: Context): android.app.PendingIntent? =
        (ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.nextAlarmClock?.showIntent
            ?: android.app.PendingIntent.getActivity(ctx, 7001, Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), android.app.PendingIntent.FLAG_IMMUTABLE)

    fun openDateSettings(ctx: Context): Boolean = start(ctx, Intent(android.provider.Settings.ACTION_DATE_SETTINGS))

    fun openUrl(ctx: Context, url: String): Boolean = start(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    private fun start(ctx: Context, intent: Intent): Boolean =
        runCatching { ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
}
