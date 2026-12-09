package com.clockweather.app.data

import android.app.NotificationManager
import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.clockweather.app.R
import java.util.concurrent.TimeUnit

/**
 * Once a day: asks the release manifest whether a newer ClockWise exists. Only a version number is compared; nothing is downloaded or installed
 * without the owner's tap. A newer version is remembered (banner on the home screen) and announced once by a quiet notification when allowed.
 */
class UpdateCheckWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        val ctx = applicationContext
        if (!SettingsStore.load(ctx).autoUpdateCheck) return Result.success()
        when (val r = Updater.check(ctx)) {
            is Updater.Check.Available -> {
                Updater.setPending(ctx, r.remote)
                if (Updater.firstTimeSeen(ctx, r.remote)) {
                    Notifier.post(ctx, "update", 4711, ctx.getString(R.string.update_notif_title), ctx.getString(R.string.update_notif_text, r.remote.versionName),
                        screen = "settings", channelName = R.string.channel_update, importance = NotificationManager.IMPORTANCE_DEFAULT)
                }
            }
            is Updater.Check.UpToDate -> Updater.setPending(ctx, null)
            is Updater.Check.Failed -> return Result.success() // try again tomorrow; a missing network is not an error
        }
        return Result.success()
    }

    companion object {
        private const val NAME = "update-check"

        /** Idempotent: call on every app start. [enabled] false cancels the daily check. */
        fun schedule(ctx: Context, enabled: Boolean) {
            val wm = WorkManager.getInstance(ctx)
            if (!enabled) { wm.cancelUniqueWork(NAME); return }
            val c = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            wm.enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<UpdateCheckWorker>(24, TimeUnit.HOURS).setConstraints(c).build())
        }
    }
}
