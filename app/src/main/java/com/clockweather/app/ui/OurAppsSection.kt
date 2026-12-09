package com.clockweather.app.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import com.clockweather.app.data.AppInstaller
import com.clockweather.app.data.Updater
import com.clockweather.core.update.OurApp
import com.clockweather.core.update.OurApps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private sealed interface AppUi {
    data object Idle : AppUi
    data class Downloading(val pct: Int) : AppUi
    data class Ready(val file: File) : AppUi
    data class Problem(val messageRes: Int) : AppUi
}

/** Settings section: the owner's other apps, each with its state and a download / update button. */
@Composable
fun OurAppsSection(hebrew: Boolean) {
    val ctx = LocalContext.current
    val installedCount = OurApps.ALL.count { AppInstaller.installedVersion(ctx, it) != null }
    SectionCard(stringResource(R.string.sec_apps), stringResource(R.string.sec_apps_sum, installedCount, OurApps.ALL.size)) {
        Text(stringResource(R.string.apps_hint), style = MaterialTheme.typography.bodySmall)
        OurApps.ALL.forEach { app -> OurAppRow(app, hebrew) }
    }
}

/** One app: name, installed version, and Open / Download-and-install. Also used by the dashboard cards that need an app that is not installed. */
@Composable
fun OurAppRow(app: OurApp, hebrew: Boolean, compact: Boolean = false) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<AppUi>(AppUi.Idle) }
    var version by remember { mutableStateOf(AppInstaller.installedVersion(ctx, app)) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!compact) {
            Text(if (hebrew) app.he else app.en, style = MaterialTheme.typography.titleSmall)
            Text(if (version != null) stringResource(R.string.app_installed, version ?: "") else stringResource(R.string.app_not_installed), style = MaterialTheme.typography.bodySmall)
        }
        when (val s = state) {
            is AppUi.Problem -> Text(stringResource(s.messageRes), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            is AppUi.Downloading -> { Text(stringResource(R.string.update_downloading, s.pct)); LinearProgressIndicator(progress = { s.pct / 100f }, modifier = Modifier.fillMaxWidth()) }
            is AppUi.Ready -> {
                if (!Updater.canInstall(ctx)) Text(stringResource(R.string.update_allow_hint), style = MaterialTheme.typography.bodySmall)
                Button(onClick = {
                    if (!Updater.canInstall(ctx)) ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    else if (!AppInstaller.install(ctx, app, s.file)) state = AppUi.Problem(R.string.update_install_error)
                    else version = AppInstaller.installedVersion(ctx, app)
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(if (Updater.canInstall(ctx)) R.string.update_install else R.string.update_allow)) }
            }
            AppUi.Idle -> {}
        }
        if (state !is AppUi.Downloading && state !is AppUi.Ready) {
            Button(onClick = {
                state = AppUi.Downloading(0)
                scope.launch {
                    val (file, reason) = withContext(Dispatchers.IO) { AppInstaller.download(ctx, app) { pct -> state = AppUi.Downloading(pct) } }
                    val problem = if (file == null) null else withContext(Dispatchers.IO) { AppInstaller.verify(ctx, app, file) }
                    state = when {
                        file == null -> AppUi.Problem(if (reason == "hash") R.string.update_verify_error else R.string.update_download_error)
                        problem == "not_newer" -> { file.delete(); AppUi.Problem(R.string.app_up_to_date) }
                        problem != null -> { file.delete(); AppUi.Problem(R.string.update_verify_error) }
                        else -> AppUi.Ready(file)
                    }
                }
            }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(if (version == null) R.string.app_download else R.string.app_update)) }
        }
        if (version != null) OutlinedButton(onClick = {
            ctx.packageManager.getLaunchIntentForPackage(app.pkg)?.let { ctx.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(R.string.app_open)) }
    }
}
