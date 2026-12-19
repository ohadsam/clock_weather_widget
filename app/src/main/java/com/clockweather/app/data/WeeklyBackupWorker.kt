package com.clockweather.app.data

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.clockweather.core.look.LookCode
import java.util.concurrent.TimeUnit

/** Once a week (opt-in): writes the same text as "Save backup to a file" into Downloads (MediaStore, no storage permission; Android 10+ only). Never reads anything back. */
class WeeklyBackupWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        val ctx = applicationContext
        val s = SettingsStore.load(ctx)
        if (!s.weeklyBackup || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return Result.success()
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, "ClockWise-backup.txt")
                put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                put(MediaStore.Downloads.RELATIVE_PATH, "Download/")
            }
            val uri = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return Result.success()
            ctx.contentResolver.openOutputStream(uri)?.use { it.write(LookCode.encodeBackup(s).toByteArray(Charsets.UTF_8)) }
        }
        return Result.success()
    }

    companion object {
        private const val NAME = "weekly-backup"
        fun schedule(ctx: Context, enabled: Boolean) {
            val wm = WorkManager.getInstance(ctx)
            if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) { wm.cancelUniqueWork(NAME); return }
            wm.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<WeeklyBackupWorker>(7, TimeUnit.DAYS).build())
        }
    }
}
