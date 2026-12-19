package com.clockweather.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.clockweather.app.data.SettingsStore
import com.clockweather.app.data.WeatherWorker
import com.clockweather.app.ui.BedsideScreen
import com.clockweather.app.ui.ClockWeatherTheme
import com.clockweather.app.ui.DashDetailScreen
import com.clockweather.app.ui.HomeScreen
import com.clockweather.app.ui.PlacePickerScreen
import com.clockweather.app.ui.SettingsScreen
import com.clockweather.app.ui.WeatherScreen
import com.clockweather.app.widget.ClockWidgetProvider
import com.clockweather.app.widget.Snapshot
import com.clockweather.core.dashboard.DashTile
import com.clockweather.core.widget.WidgetSettings

/** The app: Home (live widget preview) -> Settings / Weather details. One activity, simple state-based navigation. */
class MainActivity : ComponentActivity() {
    override fun onStart() {
        super.onStart()
        // every time the app opens (throttled to 30 min inside): look for a newer ClockWise, so the banner does not depend on the daily job
        val app = applicationContext
        if (com.clockweather.app.data.SettingsStore.load(app).autoUpdateCheck) Thread { runCatching { com.clockweather.app.data.Updater.runCheck(app) } }.start()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val start = intent.getStringExtra(EXTRA_SCREEN) ?: "home"
        // the widget's alarm row: hand over to the alarm app; no screen of ours unless nothing on the phone can show alarms
        if (start == "openalarm" && com.clockweather.app.data.SourceApps.openAlarmApp(this)) { finish(); return }
        setContent { ClockWeatherTheme { AppRoot(if (start == "openalarm") "detail:alarm" else start) } }
    }

    companion object { const val EXTRA_SCREEN = "screen" }
}

@Composable
private fun AppRoot(start: String) {
    val ctx = LocalContext.current
    var settings by remember { mutableStateOf(SettingsStore.load(ctx)) }
    val startTile = if (start.startsWith("detail:")) DashTile.byId(start.removePrefix("detail:")) else null
    var screen by remember { mutableStateOf(if (startTile != null) "detail" else if (start in setOf("settings", "weather", "bedside", "desk")) start else "home") }
    var detail by remember { mutableStateOf(startTile) }
    var weatherPlace by remember { mutableStateOf<String?>(null) }

    androidx.compose.runtime.LaunchedEffect(Unit) { com.clockweather.app.data.UpdateCheckWorker.schedule(ctx, settings.autoUpdateCheck); com.clockweather.app.data.WeeklyBackupWorker.schedule(ctx, settings.weeklyBackup) }

    fun update(new: WidgetSettings) {
        val s = new.sanitized()
        val old = settings
        settings = s
        SettingsStore.save(ctx, s)
        Snapshot.invalidateAgenda()
        ClockWidgetProvider.updateAll(ctx)
        if (s.weeklyBackup != old.weeklyBackup) com.clockweather.app.data.WeeklyBackupWorker.schedule(ctx, s.weeklyBackup)
        if (s.autoUpdateCheck != old.autoUpdateCheck) com.clockweather.app.data.UpdateCheckWorker.schedule(ctx, s.autoUpdateCheck)
        if (s.places != old.places || s.worldPlaces != old.worldPlaces || s.activePlaceId != old.activePlaceId) WeatherWorker.refreshNow(ctx)
    }

    var showGuide by remember { mutableStateOf(!com.clockweather.app.ui.GuidePrefs.seen(ctx)) }
    BackHandler(enabled = screen != "home") { screen = "home" }
    if (showGuide) com.clockweather.app.ui.GuideDialog { com.clockweather.app.ui.GuidePrefs.setSeen(ctx); showGuide = false }
    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        when (screen) {
            "settings" -> SettingsScreen(settings, ::update, onSearch = { screen = "search" }) { screen = "home" }
            "search" -> com.clockweather.app.ui.SearchScreen(onBack = { screen = "home" }) { action ->
                when (action) {
                    is com.clockweather.app.ui.SearchAction.Section -> { com.clockweather.app.ui.SearchNav.pending = action.title; screen = "settings" }
                    is com.clockweather.app.ui.SearchAction.Screen -> { weatherPlace = null; screen = action.name }
                    is com.clockweather.app.ui.SearchAction.Tile -> when (action.tile) {
                        DashTile.DATE, DashTile.ALARM, DashTile.AGENDA, DashTile.SUN -> { detail = action.tile; screen = "detail" }
                        DashTile.WEATHER, DashTile.PLACES -> { weatherPlace = null; screen = "weather" }
                        DashTile.MAP, DashTile.WORLD_PLACES -> screen = "map"
                        DashTile.BEDSIDE -> screen = "bedside"
                        else -> screen = "home"
                    }
                }
            }
            "bedside" -> BedsideScreen(settings, nightMode = true) { screen = "home" }
            "desk" -> BedsideScreen(settings, nightMode = false) { screen = "home" }
            "map" -> PlacePickerScreen(settings, ::update) { screen = "home" }
            "weather" -> WeatherScreen(settings, weatherPlace) { screen = "home" }
            "detail" -> detail?.let { DashDetailScreen(it, settings) { screen = "home" } } ?: run { screen = "home" }
            else -> HomeScreen(
                settings, onSettings = { screen = "settings" }, onSearch = { screen = "search" }, onOpenWeather = { weatherPlace = it; screen = "weather" },
                onOpenDetail = { detail = it; screen = "detail" }, onOpenMap = { screen = "map" }, onOpenBedside = { screen = "bedside" }, onChange = ::update,
            )
        }
    }
}
