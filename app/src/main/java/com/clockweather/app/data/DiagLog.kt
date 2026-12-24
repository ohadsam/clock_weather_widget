package com.clockweather.app.data

import android.content.Context
import android.os.Build
import android.os.PowerManager
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * A small on-device diagnostic log (Settings -> Widget status): when ticks ran and how late, when alarms were armed, screen wake-ups and
 * errors. It exists so a stuck clock can be explained from facts. It holds no places, titles, names or other personal data, never leaves
 * the phone unless the owner copies or shares it, and keeps only the newest ~200 KB.
 */
object DiagLog {
    private const val MAX_BYTES = 200_000L
    private val lock = Any()
    private val stamp = DateTimeFormatter.ofPattern("MM-dd HH:mm:ss.SSS")

    private fun file(ctx: Context) = File(ctx.applicationContext.filesDir, "diag.log")

    fun log(ctx: Context, msg: String) {
        runCatching {
            synchronized(lock) {
                val f = file(ctx)
                if (f.length() > MAX_BYTES) f.writeText(f.readLines().takeLast(1200).joinToString("\n", postfix = "\n"))
                f.appendText(stamp.format(Instant.now().atZone(ZoneId.systemDefault())) + " " + msg + "\n")
            }
        }
    }

    /** Logs a failure with the first lines of its stack, so a silent crash in a background tick is visible. */
    fun error(ctx: Context, where: String, t: Throwable) =
        log(ctx, "ERROR $where: ${t.javaClass.simpleName}: ${t.message?.take(120)} @ " + t.stackTrace.take(4).joinToString(" < ") { "${it.fileName}:${it.lineNumber}" })

    /** The newest [maxLines] lines, oldest first. */
    fun read(ctx: Context, maxLines: Int = 300): String = runCatching { synchronized(lock) { file(ctx).takeIf { it.exists() }?.readLines()?.takeLast(maxLines)?.joinToString("\n") ?: "" } }.getOrDefault("")

    fun clear(ctx: Context) { runCatching { synchronized(lock) { file(ctx).delete() } } }

    /** Device and power facts that explain delayed alarms (no personal data). */
    fun header(ctx: Context): String {
        val pm = ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager
        val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am?.canScheduleExactAlarms() == true
        val version = runCatching { Updater.installedName(ctx) }.getOrDefault("?")
        return "ClockWise $version | ${Build.MANUFACTURER} ${Build.MODEL} | Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) | " +
            "exactAlarms=$exact | batteryUnrestricted=${pm?.isIgnoringBatteryOptimizations(ctx.packageName)} | powerSave=${pm?.isPowerSaveMode} | doze=${pm?.isDeviceIdleMode} | tz=${ZoneId.systemDefault()} | standbyBucket=${bucket(ctx)} | alarmType=RTC (does not wake a sleeping phone; screen-on redraws instead)"
    }

    private fun bucket(ctx: Context): String = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) "n/a" else runCatching {
        val b = (ctx.getSystemService(Context.USAGE_STATS_SERVICE) as android.app.usage.UsageStatsManager).appStandbyBucket
        when (b) { 5 -> "EXEMPTED"; 10 -> "ACTIVE"; 20 -> "WORKING_SET"; 30 -> "FREQUENT"; 40 -> "RARE"; 45 -> "RESTRICTED"; 50 -> "NEVER"; else -> b.toString() }
    }.getOrDefault("?")

    /** Short state for tick lines: screen, doze, power saver. */
    fun state(ctx: Context): String {
        val pm = ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return "?"
        return "screen=${if (pm.isInteractive) "on" else "off"} doze=${pm.isDeviceIdleMode} save=${pm.isPowerSaveMode}"
    }
}
