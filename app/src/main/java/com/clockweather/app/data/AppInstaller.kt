package com.clockweather.app.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import com.clockweather.core.update.OurApp
import com.clockweather.core.update.OurApps
import com.clockweather.core.update.UpdateMath
import java.io.File
import java.security.MessageDigest

/**
 * Download and install one of the owner's OTHER apps (PresentSimple / SoundLikeIt) from its GitHub release, like the store does.
 * Safety: the host must pass [UpdateMath.validUrl]; the SHA-256 from the release's `.sha256` file must match when the file exists;
 * the package name must be the expected one; when the app is already installed the signing key must be the same. Every function blocks.
 */
object AppInstaller {
    fun installedVersion(ctx: Context, app: OurApp): String? =
        runCatching { ctx.packageManager.getPackageInfo(app.pkg, 0).versionName }.getOrNull()

    /** Null = downloaded and verified; otherwise a short reason code (network / hash / too_big). */
    fun download(ctx: Context, app: OurApp, onProgress: (Int) -> Unit): Pair<File?, String?> {
        val expected = app.shaUrl?.let { Updater.fetchText(it, 1024) }?.let { OurApps.parseSha(it) }
        val dir = File(ctx.cacheDir, "updates").apply { mkdirs() }
        val dest = File(dir, app.id + ".apk").also { it.delete() }
        val conn = Updater.open(app.apkUrl) ?: return null to "network"
        return try {
            val total = conn.contentLengthLong
            if (total > UpdateMath.MAX_APK_BYTES) return null to "too_big"
            val md = MessageDigest.getInstance("SHA-256")
            var done = 0L; var last = -1
            conn.inputStream.use { input ->
                dest.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf); if (n < 0) break
                        done += n
                        if (done > UpdateMath.MAX_APK_BYTES) { dest.delete(); return null to "too_big" }
                        md.update(buf, 0, n); out.write(buf, 0, n)
                        if (total > 0) { val pct = (done * 100 / total).toInt(); if (pct != last) { last = pct; onProgress(pct) } }
                    }
                }
            }
            val hex = md.digest().joinToString("") { "%02x".format(it) }
            if (expected != null && !UpdateMath.sha256Matches(expected, hex)) { dest.delete(); null to "hash" } else dest to null
        } catch (_: Exception) { dest.delete(); null to "network" } finally { conn.disconnect() }
    }

    /** Null when the file may be installed as [app]; otherwise a reason code (unreadable / package / signature). */
    fun verify(ctx: Context, app: OurApp, file: File): String? {
        val pm = ctx.packageManager
        @Suppress("DEPRECATION")
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val archive = pm.getPackageArchiveInfo(file.path, flags) ?: return "unreadable"
        if (archive.packageName != app.pkg) return "package"
        val installed = runCatching { pm.getPackageInfo(app.pkg, flags) }.getOrNull() ?: return null
        if (PackageInfoCompat.getLongVersionCode(archive) <= PackageInfoCompat.getLongVersionCode(installed)) return "not_newer"
        return if (signers(archive).isNotEmpty() && signers(archive) == signers(installed)) null else "signature"
    }

    @Suppress("DEPRECATION")
    private fun signers(info: android.content.pm.PackageInfo): Set<String> =
        (if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners else info.signatures)?.map { it.toCharsString() }?.toSet() ?: emptySet()

    /** Hands the APK to the system installer (a new install or an update of that app); the result arrives in [InstallReceiver]. */
    fun install(ctx: Context, app: OurApp, file: File): Boolean = try {
        val installer = ctx.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply { setAppPackageName(app.pkg) }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            file.inputStream().use { input -> session.openWrite(app.id + ".apk", 0, file.length()).use { out -> input.copyTo(out); session.fsync(out) } }
            val intent = Intent(ctx, InstallReceiver::class.java).setAction(Updater.ACTION_INSTALL_RESULT).setPackage(ctx.packageName)
            val mutable = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
            session.commit(PendingIntent.getBroadcast(ctx, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or mutable).intentSender)
        }
        true
    } catch (_: Exception) { false }
}
