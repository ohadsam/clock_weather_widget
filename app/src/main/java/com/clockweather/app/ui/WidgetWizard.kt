package com.clockweather.app.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import com.clockweather.app.R
import com.clockweather.app.data.CalendarChangeWorker
import com.clockweather.app.data.FindMyCarSource
import com.clockweather.app.data.SettingsStore
import com.clockweather.app.data.StepWorker
import com.clockweather.app.music.MusicWatcher
import com.clockweather.app.widget.ArtCache
import com.clockweather.app.widget.ClockWidgetProvider
import com.clockweather.core.widget.ClockStyle
import com.clockweather.core.widget.Need
import com.clockweather.core.widget.Palettes
import com.clockweather.core.widget.WidgetFit
import com.clockweather.core.widget.WidgetWizard

/**
 * The add-widget wizard (opened by the launcher when a widget is placed): 1 what this widget is, 2 look, 3 what to show, 4 permissions and other apps
 * the choices need, 5 the size that fits and a better widget type if there is one. The choices are saved as this widget's own override of the
 * global settings. All decisions are in the pure core `WidgetWizard` / `WidgetFit`.
 */
@Composable
fun WidgetWizard(widgetId: Int, onOpenSettings: () -> Unit, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val hebrew = remember { java.util.Locale.getDefault().language == "iw" || java.util.Locale.getDefault().language == "he" }
    val kind = remember { ClockWidgetProvider.kindOf(ctx, widgetId) }
    val global = remember { SettingsStore.load(ctx) }
    val (wDp, hDp) = remember { ClockWidgetProvider.sizeOf(ctx, widgetId) }
    var work by remember { mutableStateOf(global.perWidget[widgetId.toString()]?.applyTo(global) ?: global) }
    val options = remember { WidgetWizard.options(kind) }
    val hasStyle = remember { WidgetWizard.hasClockStyle(kind) }
    val needs = WidgetWizard.needs(kind, work)
    // the steps that have something to show: the look step only for a type with a clock, the content step only when there is a choice
    val steps = remember { buildList { add("intro"); add("look"); if (options.isNotEmpty()) add("content"); add("needs"); add("size") } }
    var step by remember { mutableIntStateOf(0) }

    fun finish() {
        val o = WidgetWizard.toOverride(global, work)
        val s = global.copy(perWidget = if (o.isEmpty) global.perWidget - widgetId.toString() else global.perWidget + (widgetId.toString() to o)).sanitized()
        SettingsStore.save(ctx, s)
        ClockWidgetProvider.updateAll(ctx)
        onDone()
    }

    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Text(stringResource(R.string.wiz_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
            Text(stringResource(R.string.wiz_step, step + 1, steps.size), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 16.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (steps[step]) {
                    "intro" -> IntroStep(kind, wDp, hDp, hebrew)
                    "look" -> LookStep(work, hasStyle, hebrew) { work = it }
                    "content" -> ContentStep(work, options, hebrew) { work = it }
                    "needs" -> NeedsStep(needs, onOpenApps = onOpenSettings)
                    "size" -> SizeStep(kind, work, wDp, hDp, hebrew)
                }
            }
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (step > 0) OutlinedButton(onClick = { step-- }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.wiz_back)) }
                else TextButton(onClick = onDone, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.wiz_skip)) }
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                    if (step < steps.lastIndex) Button(onClick = { step++ }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.wiz_next)) }
                    else Button(onClick = { finish() }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.wiz_finish)) }
                }
            }
        }
    }
}

@Composable
private fun IntroStep(kind: com.clockweather.core.widget.WidgetKind, wDp: Int, hDp: Int, hebrew: Boolean) {
    val ctx = LocalContext.current
    Text(stringResource(R.string.wiz_intro_title, if (hebrew) kind.he else kind.en), style = MaterialTheme.typography.titleMedium)
    ArtCache.get(ctx, "preview_kind_" + kind.id)?.let { Image(it.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp)) }
    Text(stringResource(R.string.wiz_intro_body), style = MaterialTheme.typography.bodyMedium)
    Text(stringResource(R.string.wiz_current_size, wDp, hDp, WidgetFit.cellsFor(wDp), WidgetFit.cellsFor(hDp)), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun LookStep(s: com.clockweather.core.widget.WidgetSettings, hasStyle: Boolean, hebrew: Boolean, onChange: (com.clockweather.core.widget.WidgetSettings) -> Unit) {
    Text(stringResource(R.string.wiz_look), style = MaterialTheme.typography.titleMedium)
    if (hasStyle) {
        Text(stringResource(R.string.clock_style), style = MaterialTheme.typography.titleSmall)
        ChipRow(ClockStyle.values().map { it to stringResource(styleName(it)) }, { it == s.clockStyle }, { onChange(s.copy(clockStyle = it)) })
    }
    Text(stringResource(R.string.palette), style = MaterialTheme.typography.titleSmall)
    ChipRow(Palettes.ALL.map { it.id to (if (hebrew) it.he else it.en) }, { it == s.paletteId }, { onChange(s.copy(paletteId = it, seasonalTheme = false, autoDayNight = false)) })
}

@Composable
private fun ContentStep(s: com.clockweather.core.widget.WidgetSettings, options: List<com.clockweather.core.widget.WizardOption>, hebrew: Boolean, onChange: (com.clockweather.core.widget.WidgetSettings) -> Unit) {
    Text(stringResource(R.string.wiz_content), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(R.string.wiz_content_hint), style = MaterialTheme.typography.bodySmall)
    for (o in options) SwitchRow(if (hebrew) o.he else o.en, o.get(s)) { onChange(o.set(s, it)) }
}

@Composable
private fun NeedsStep(needs: List<Need>, onOpenApps: () -> Unit) {
    val ctx = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) refresh++ }
        owner.lifecycle.addObserver(obs); onDispose { owner.lifecycle.removeObserver(obs) }
    }
    val location = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val calendar = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) CalendarChangeWorker.schedule(ctx); refresh++ }
    val steps = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) StepWorker.schedule(ctx); refresh++ }
    val music = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) ClockWidgetProvider.updateAll(ctx); refresh++ }
    val parking = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    Text(stringResource(R.string.wiz_needs), style = MaterialTheme.typography.titleMedium)
    if (needs.isEmpty()) { Text(stringResource(R.string.wiz_needs_ok), style = MaterialTheme.typography.bodyMedium); return }
    Text(stringResource(R.string.wiz_needs_hint), style = MaterialTheme.typography.bodySmall)
    refresh.let { }
    for (n in needs) when (n) {
        Need.LOCATION -> NeedRow(stringResource(R.string.perm_location), stringResource(R.string.perm_location_why), has(ctx, Manifest.permission.ACCESS_COARSE_LOCATION)) { location.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
        Need.CALENDAR -> NeedRow(stringResource(R.string.perm_calendar), stringResource(R.string.perm_calendar_why), has(ctx, Manifest.permission.READ_CALENDAR)) { calendar.launch(Manifest.permission.READ_CALENDAR) }
        Need.STEPS -> NeedRow(stringResource(R.string.perm_steps), stringResource(R.string.perm_steps_why), has(ctx, Manifest.permission.ACTIVITY_RECOGNITION)) { steps.launch(Manifest.permission.ACTIVITY_RECOGNITION) }
        Need.MUSIC_APP -> AppNeedRow(stringResource(R.string.perm_music), stringResource(R.string.perm_music_why), "SoundLikeIt", MusicWatcher.installed(ctx), MusicWatcher.granted(ctx), { music.launch(MusicWatcher.PERMISSION) }, onOpenApps)
        Need.PARKING_APP -> AppNeedRow(stringResource(R.string.perm_parking), stringResource(R.string.perm_parking_why), "FindMyCar", FindMyCarSource.installed(ctx), FindMyCarSource.granted(ctx), { parking.launch(FindMyCarSource.PERMISSION) }, onOpenApps)
        Need.SPECIAL_EVENTS_APP -> Unit
    }
}

@Composable
private fun NeedRow(title: String, why: String, granted: Boolean, allow: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text((if (granted) "✓ " else "○ ") + title, style = MaterialTheme.typography.titleSmall)
        Text(why, style = MaterialTheme.typography.bodySmall)
        if (!granted) OutlinedButton(onClick = allow, modifier = Modifier.padding(top = 4.dp).heightIn(min = 48.dp)) { Text(stringResource(R.string.perm_allow)) }
    }
}

@Composable
private fun AppNeedRow(title: String, why: String, appName: String, installed: Boolean, granted: Boolean, allow: () -> Unit, openApps: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text((if (installed && granted) "✓ " else "○ ") + title, style = MaterialTheme.typography.titleSmall)
        Text(why, style = MaterialTheme.typography.bodySmall)
        if (!installed) {
            Text(stringResource(R.string.wiz_app_missing, appName), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = openApps, modifier = Modifier.padding(top = 4.dp).heightIn(min = 48.dp)) { Text(stringResource(R.string.wiz_open_apps)) }
        } else if (!granted) OutlinedButton(onClick = allow, modifier = Modifier.padding(top = 4.dp).heightIn(min = 48.dp)) { Text(stringResource(R.string.perm_allow)) }
    }
}

@Composable
private fun SizeStep(kind: com.clockweather.core.widget.WidgetKind, work: com.clockweather.core.widget.WidgetSettings, wDp: Int, hDp: Int, hebrew: Boolean) {
    val advice = WidgetWizard.recommendSize(kind, work, wDp, hDp)
    val best = WidgetWizard.bestKind(kind, work)
    Text(stringResource(R.string.wiz_size), style = MaterialTheme.typography.titleMedium)
    FitMessage(advice.report, wDp, hDp, hebrew)
    Text(stringResource(R.string.wiz_size_recommend, advice.cellsWide, advice.cellsHigh), style = MaterialTheme.typography.bodyMedium)
    if (best != kind) Text(stringResource(R.string.wiz_kind_suggest, if (hebrew) best.he else best.en), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.tertiary)
    Text(stringResource(R.string.wiz_done_note), style = MaterialTheme.typography.bodySmall)
}

private fun has(ctx: Context, p: String) = ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED
