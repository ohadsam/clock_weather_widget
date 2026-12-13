package com.clockweather.app.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.clockweather.app.R
import com.clockweather.app.data.AppSharer
import com.clockweather.app.data.Updater
import com.clockweather.core.update.RemoteVersion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private sealed interface UpdateUi {
    data object Idle : UpdateUi
    data object Checking : UpdateUi
    data object UpToDate : UpdateUi
    data class Available(val remote: RemoteVersion) : UpdateUi
    data class Downloading(val pct: Int) : UpdateUi
    data class Ready(val file: File, val remote: RemoteVersion) : UpdateUi
    data class Problem(val messageRes: Int) : UpdateUi
}

/** Settings section: check for updates, download + verify + install from inside the app, and share the app. */
@Composable
fun UpdatesSection(hebrew: Boolean, settings: com.clockweather.core.widget.WidgetSettings, onChange: (com.clockweather.core.widget.WidgetSettings) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<UpdateUi>(UpdateUi.Idle) }
    val version = remember { runCatching { Updater.installedName(ctx) }.getOrDefault("") }
    val lastInstall = remember { Updater.lastInstallStatus(ctx) }

    // one place for the whole flow: check -> (download -> verify -> ready); the banner starts it all, the buttons start single steps
    fun download(remote: RemoteVersion, thenInstall: Boolean) {
        state = UpdateUi.Downloading(0)
        scope.launch {
            val file = withContext(Dispatchers.IO) { Updater.download(ctx, remote) { pct -> state = UpdateUi.Downloading(pct) } }
            state = when {
                file == null -> UpdateUi.Problem(R.string.update_download_error)
                withContext(Dispatchers.IO) { Updater.verify(ctx, file) } != null -> UpdateUi.Problem(R.string.update_verify_error)
                else -> UpdateUi.Ready(file, remote)
            }
            // allowed to install: hand the verified file to the system installer right away (it asks the owner to confirm)
            if (thenInstall && state is UpdateUi.Ready && Updater.canInstall(ctx) && !Updater.install(ctx, file!!)) state = UpdateUi.Problem(R.string.update_install_error)
        }
    }
    fun check(auto: Boolean) {
        state = UpdateUi.Checking
        scope.launch {
            val r = withContext(Dispatchers.IO) { Updater.check(ctx) }
            state = when (r) {
                is Updater.Check.Available -> UpdateUi.Available(r.remote)
                is Updater.Check.UpToDate -> UpdateUi.UpToDate
                is Updater.Check.Failed -> UpdateUi.Problem(if (r.reason == "network") R.string.update_network_error else R.string.update_manifest_error)
            }
            if (auto && r is Updater.Check.Available) download(r.remote, thenInstall = true)
        }
    }
    androidx.compose.runtime.LaunchedEffect(Unit) { if (com.clockweather.app.ui.SearchNav.autoUpdate) { com.clockweather.app.ui.SearchNav.autoUpdate = false; check(auto = true) } }

    SectionCard(stringResource(R.string.sec_updates), stringResource(R.string.sec_updates_sum, version)) {
        Text(stringResource(R.string.updates_hint), style = MaterialTheme.typography.bodySmall)
        SwitchRow(stringResource(R.string.auto_update_check), settings.autoUpdateCheck) { onChange(settings.copy(autoUpdateCheck = it)) }
        if (lastInstall?.startsWith("failed") == true) Text(stringResource(R.string.update_last_failed), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        when (val s = state) {
            UpdateUi.Idle, UpdateUi.UpToDate, is UpdateUi.Problem -> {
                if (s == UpdateUi.UpToDate) Text(stringResource(R.string.update_up_to_date, version), style = MaterialTheme.typography.bodyLarge)
                if (s is UpdateUi.Problem) Text(stringResource(s.messageRes), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                Button(onClick = { check(auto = false) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.update_check)) }
            }
            UpdateUi.Checking -> { Text(stringResource(R.string.update_checking)); LinearProgressIndicator(Modifier.fillMaxWidth()) }
            is UpdateUi.Available -> {
                Text(stringResource(R.string.update_available, s.remote.versionName), style = MaterialTheme.typography.titleSmall)
                if (s.remote.notes.isNotBlank()) Text(s.remote.notes, style = MaterialTheme.typography.bodySmall)
                Button(onClick = { download(s.remote, thenInstall = false) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.update_download)) }
            }
            is UpdateUi.Downloading -> { Text(stringResource(R.string.update_downloading, s.pct)); LinearProgressIndicator(progress = { s.pct / 100f }, modifier = Modifier.fillMaxWidth()) }
            is UpdateUi.Ready -> {
                Text(stringResource(R.string.update_ready, s.remote.versionName), style = MaterialTheme.typography.titleSmall)
                if (!Updater.canInstall(ctx)) Text(stringResource(R.string.update_allow_hint), style = MaterialTheme.typography.bodySmall)
                Button(onClick = {
                    if (!Updater.canInstall(ctx)) ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    else if (!Updater.install(ctx, s.file)) state = UpdateUi.Problem(R.string.update_install_error)
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(if (Updater.canInstall(ctx)) R.string.update_install else R.string.update_allow)) }
            }
        }
        Text(stringResource(R.string.share_title), style = MaterialTheme.typography.titleSmall)
        OutlinedButton(onClick = { AppSharer.shareWhatsApp(ctx, hebrew) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.share_whatsapp)) }
        OutlinedButton(onClick = { AppSharer.shareEmail(ctx, hebrew, ctx.getString(R.string.share_email_subject)) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.share_email)) }
        OutlinedButton(onClick = { AppSharer.shareLink(ctx, hebrew) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.share_link)) }
        OutlinedButton(onClick = { AppSharer.shareApk(ctx) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.share_apk)) }
    }
}

/** Home screen: a quiet line when the daily check found a newer ClockWise; tap opens Settings, where the update is downloaded and installed. */
@Composable
fun UpdateBanner(onOpenSettings: () -> Unit) {
    val ctx = LocalContext.current
    androidx.compose.runtime.LaunchedEffect(Unit) { Updater.live.value = Updater.pendingVersion(ctx) }
    val pending = Updater.live.value ?: return
    androidx.compose.material3.Card(onClick = {
        // open Settings straight at the Updates section and let it check, download and offer the install
        com.clockweather.app.ui.SearchNav.pending = ctx.getString(R.string.sec_updates)
        com.clockweather.app.ui.SearchNav.autoUpdate = true
        onOpenSettings()
    }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(stringResource(R.string.update_banner, pending), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(12.dp))
    }
}
