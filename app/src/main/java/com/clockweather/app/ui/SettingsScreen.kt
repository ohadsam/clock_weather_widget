package com.clockweather.app.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.clockweather.app.R
import com.clockweather.app.data.AlarmSource
import com.clockweather.app.data.CalendarSource
import com.clockweather.app.data.LocationSource
import com.clockweather.app.data.StepSource
import com.clockweather.app.data.StepWorker
import com.clockweather.app.data.WeatherRepository
import com.clockweather.core.clock.WorldClock
import com.clockweather.core.weather.OpenMeteo
import com.clockweather.core.widget.ClockStyle
import com.clockweather.core.widget.ClockZoneSetting
import com.clockweather.core.widget.Palettes
import com.clockweather.core.widget.PocketMetal
import com.clockweather.core.widget.PlaceSetting
import com.clockweather.core.widget.Preset
import com.clockweather.core.widget.WidgetSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** All options, grouped in collapsed sections with a one-line summary each. Every change is applied immediately. */
@Composable
fun SettingsScreen(s: WidgetSettings, onChange: (WidgetSettings) -> Unit, onSearch: () -> Unit = {}, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val rainPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val stepPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) { StepWorker.schedule(ctx); Thread { StepSource.refresh(ctx); com.clockweather.app.widget.ClockWidgetProvider.updateAll(ctx) }.start() }
    }
    val hebrew = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language.let { it == "he" || it == "iw" }
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(stringResource(R.string.settings), stringResource(R.string.back), onBack) {
            androidx.compose.material3.IconButton(onClick = onSearch) { androidx.compose.material3.Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.search_title)) }
        }
        // the widget as it looks with the current options stays in view while the options scroll below it
        SettingsPreview(s)
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {

        SectionCard(stringResource(R.string.sec_look), stringResource(R.string.sec_look_sum, stringResource(styleName(s.clockStyle)), s.backgroundAlphaPct), startOpen = true) {
            Text(stringResource(R.string.themes_gallery), style = MaterialTheme.typography.titleSmall)
            ChipRow(com.clockweather.core.widget.Themes.ALL.map { it to (if (hebrew) it.he else it.en) }, { false }, { onChange(it.apply(s)) })
            Text(stringResource(R.string.themes_hint), style = MaterialTheme.typography.bodySmall)
            ChipRow(ClockStyle.values().map { it to stringResource(styleName(it)) }, { it == s.clockStyle }, { onChange(s.copy(clockStyle = it)) })
            if (s.clockStyle == ClockStyle.POCKET) {
                Text(stringResource(R.string.pocket_metal), style = MaterialTheme.typography.titleSmall)
                ChipRow(PocketMetal.values().map { it.id to (if (hebrew) it.he else it.en) }, { it == s.pocketMetal }, { onChange(s.copy(pocketMetal = it)) })
            }
            Text(stringResource(R.string.presets), style = MaterialTheme.typography.titleSmall)
            ChipRow(Preset.values().map { it to (if (hebrew) it.he else it.en) }, { false }, { onChange(it.apply(s)) })
            Text(stringResource(R.string.number_font), style = MaterialTheme.typography.titleSmall)
            ChipRow(com.clockweather.core.widget.NumberFont.values().map { it to (if (hebrew) it.he else it.en) }, { it.id == s.numberFont }, { onChange(s.copy(numberFont = it.id)) })
            Text(stringResource(R.string.palette), style = MaterialTheme.typography.titleSmall)
            ChipRow(Palettes.ALL.map { it.id to (if (hebrew) it.he else it.en) }, { it == s.paletteId }, { onChange(s.copy(paletteId = it, seasonalTheme = false, autoDayNight = false)) })
            Text(stringResource(R.string.palette_hint), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.card_color), style = MaterialTheme.typography.titleSmall)
            ChipRow(listOf(com.clockweather.core.widget.CardColors.AUTO to stringResource(R.string.card_color_auto)) + com.clockweather.core.widget.CardColors.ALL.map { it.id to (if (hebrew) it.he else it.en) }, { it == s.cardColor }, { onChange(s.copy(cardColor = it)) })
            Text(stringResource(R.string.bg_gradient), style = MaterialTheme.typography.titleSmall)
            ChipRow(listOf(com.clockweather.core.widget.BackgroundGradients.NONE to stringResource(R.string.bg_gradient_none)) + com.clockweather.core.widget.BackgroundGradients.ALL.map { it.id to (if (hebrew) it.he else it.en) }, { it == s.backgroundGradient }, { id -> onChange(s.copy(backgroundGradient = id, backgroundAlphaPct = if (id != com.clockweather.core.widget.BackgroundGradients.NONE && s.backgroundAlphaPct < 40) 85 else s.backgroundAlphaPct)) })
            SliderRow(stringResource(R.string.bg_transparency), 100 - s.backgroundAlphaPct, 0..100, "${100 - s.backgroundAlphaPct}%") { onChange(s.copy(backgroundAlphaPct = 100 - it)) }
            SliderRow(stringResource(R.string.text_size), s.textScalePct, 70..160, "${s.textScalePct}%") { onChange(s.copy(textScalePct = it)) }
            Text(stringResource(R.string.text_color), style = MaterialTheme.typography.titleSmall)
            ChipRow(WidgetSettings.TEXT_COLORS.map { it to stringResource(when (it) { "light" -> R.string.tc_light; "dark" -> R.string.tc_dark; "gold" -> R.string.tc_gold; "sky" -> R.string.tc_sky; "mint" -> R.string.tc_mint; "rose" -> R.string.tc_rose; else -> R.string.tc_auto }) }, { it == s.textColor }, { onChange(s.copy(textColor = it)) })
            Text(stringResource(R.string.text_font), style = MaterialTheme.typography.titleSmall)
            ChipRow(com.clockweather.core.widget.NumberFont.values().map { it to (if (hebrew) it.he else it.en) }, { it.id == s.textFont }, { onChange(s.copy(textFont = it.id)) })
            Text(stringResource(R.string.text_color_each), style = MaterialTheme.typography.titleSmall)
            for (el in WidgetSettings.TEXT_ELEMENTS) {
                Text(stringResource(when (el) { "date" -> R.string.te_date; "alarm" -> R.string.te_alarm; "timers" -> R.string.te_timers; "world" -> R.string.te_world; "times" -> R.string.te_times; else -> R.string.te_footer }), style = MaterialTheme.typography.bodySmall)
                ChipRow(WidgetSettings.TEXT_COLORS.map { it to stringResource(when (it) { "light" -> R.string.tc_light; "dark" -> R.string.tc_dark; "gold" -> R.string.tc_gold; "sky" -> R.string.tc_sky; "mint" -> R.string.tc_mint; "rose" -> R.string.tc_rose; else -> R.string.tc_auto }) }, { it == (s.elementColors[el] ?: s.textColor) }, { onChange(s.copy(elementColors = s.elementColors + (el to it))) })
            }
            if (s.elementColors.isNotEmpty()) androidx.compose.material3.TextButton(onClick = { onChange(s.copy(elementColors = emptyMap())) }) { Text(stringResource(R.string.text_color_reset)) }
            SliderRow(stringResource(R.string.text_plate), s.textPlatePct, 0..100, "${s.textPlatePct}%") { onChange(s.copy(textPlatePct = it)) }
            Text(stringResource(R.string.text_plate_hint), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.clock_face), style = MaterialTheme.typography.titleSmall)
            ChipRow(com.clockweather.core.widget.AnalogFace.values().map { it to (if (hebrew) it.he else it.en) }, { it.id == s.analogFace }, { onChange(s.copy(analogFace = it.id)) })
            Text(stringResource(R.string.dial_art), style = MaterialTheme.typography.titleSmall)
            ChipRow(com.clockweather.core.widget.DialArt.values().map { it to (if (hebrew) it.he else it.en) }, { it.id == s.dialArt }, { onChange(s.copy(dialArt = it.id)) })
            Text(stringResource(R.string.clock_hands), style = MaterialTheme.typography.titleSmall)
            ChipRow(com.clockweather.core.widget.AnalogHands.values().map { it to (if (hebrew) it.he else it.en) }, { it.id == s.analogHands }, { onChange(s.copy(analogHands = it.id)) })
            Text(stringResource(R.string.digital_style), style = MaterialTheme.typography.titleSmall)
            ChipRow(com.clockweather.core.widget.DigitalStyle.values().map { it to (if (hebrew) it.he else it.en) }, { it.id == s.digitalStyle }, { onChange(s.copy(digitalStyle = it.id)) })
            SwitchRow(stringResource(R.string.golden_clock), s.goldenClock) { onChange(s.copy(goldenClock = it)) }
            Text(stringResource(R.string.golden_clock_hint), style = MaterialTheme.typography.bodySmall)
            SliderRow(stringResource(R.string.panel_opacity), s.panelAlphaPct, 0..100, "${s.panelAlphaPct}%") { onChange(s.copy(panelAlphaPct = it)) }
            SliderRow(stringResource(R.string.corner_radius), s.cornerRadiusDp, 0..36, "${s.cornerRadiusDp} dp") { onChange(s.copy(cornerRadiusDp = it)) }
            SliderRow(stringResource(R.string.clock_size), s.scalePct, 50..150, "${s.scalePct}%") { onChange(s.copy(scalePct = it)) }
            SwitchRow(stringResource(R.string.use_24h), s.use24h) { onChange(s.copy(use24h = it)) }
            SwitchRow(stringResource(R.string.calm_animations), s.calmAnimations) { onChange(s.copy(calmAnimations = it)) }
            SwitchRow(stringResource(R.string.native_clock), s.nativeClock) { onChange(s.copy(nativeClock = it)) }
            Text(stringResource(R.string.native_clock_note), style = MaterialTheme.typography.bodySmall)
            SwitchRow(stringResource(R.string.animate_weather), s.animateWeather) { onChange(s.copy(animateWeather = it)) }
            Text(stringResource(R.string.widget_language), style = MaterialTheme.typography.titleSmall)
            ChipRow(listOf("system" to R.string.lang_system, "he" to R.string.lang_he, "en" to R.string.lang_en).map { it.first to stringResource(it.second) }, { it == s.language }, { onChange(s.copy(language = it)) })
        }

        SectionCard(stringResource(R.string.sec_bedside), stringResource(R.string.sec_bedside_sum, com.clockweather.core.widget.BedsideLooks.byId(s.bedsideLook).let { if (hebrew) it.he else it.en })) {
            Text(stringResource(R.string.bedside_look_night), style = MaterialTheme.typography.titleSmall)
            ChipRow(com.clockweather.core.widget.BedsideLooks.ALL.filter { it.night }.map { it.id to (if (hebrew) it.he else it.en) }, { it == s.bedsideLook }, { onChange(s.copy(bedsideLook = it)) })
            Text(stringResource(R.string.bedside_look_desk), style = MaterialTheme.typography.titleSmall)
            ChipRow(com.clockweather.core.widget.BedsideLooks.ALL.filter { !it.night }.map { it.id to (if (hebrew) it.he else it.en) }, { it == s.deskLook }, { onChange(s.copy(deskLook = it)) })
            Text(stringResource(R.string.bedside_items), style = MaterialTheme.typography.titleSmall)
            val shown = com.clockweather.core.widget.BedsideItem.parse(s.bedsideItems)
            for (item in com.clockweather.core.widget.BedsideItem.values()) SwitchRow(if (hebrew) item.he else item.en, item in shown) { on ->
                val next = com.clockweather.core.widget.BedsideItem.values().filter { (it in shown && it != item) || (on && it == item) }
                onChange(s.copy(bedsideItems = next.joinToString(",") { it.id }))
            }
            Text(stringResource(R.string.show_bedside_button), style = MaterialTheme.typography.titleSmall)
            ChipRow(listOf(
                com.clockweather.core.widget.BedsideButtons.NONE to stringResource(R.string.bedside_btn_none),
                com.clockweather.core.widget.BedsideButtons.NIGHT to stringResource(R.string.bedside_btn_night),
                com.clockweather.core.widget.BedsideButtons.DESK to stringResource(R.string.bedside_btn_desk),
                com.clockweather.core.widget.BedsideButtons.BOTH to stringResource(R.string.bedside_btn_both),
            ), { it == s.bedsideButtons }, { onChange(s.copy(bedsideButtons = it)) })
            Text(stringResource(R.string.bedside_btn_note), style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { ctx.startActivity(android.content.Intent(ctx, com.clockweather.app.MainActivity::class.java).putExtra(com.clockweather.app.MainActivity.EXTRA_SCREEN, "bedside")) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.bedside_try_night)) }
                Button(onClick = { ctx.startActivity(android.content.Intent(ctx, com.clockweather.app.MainActivity::class.java).putExtra(com.clockweather.app.MainActivity.EXTRA_SCREEN, "desk")) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.bedside_try_desk)) }
            }
        }

        SectionCard(stringResource(R.string.sec_show), stringResource(R.string.sec_show_sum)) {
            SwitchRow(stringResource(R.string.show_clock), s.showClock) { onChange(s.copy(showClock = it)) }
            SwitchRow(stringResource(R.string.show_weather), s.showWeather) { onChange(s.copy(showWeather = it)) }
            SwitchRow(stringResource(R.string.show_hilo), s.showHiLo) { onChange(s.copy(showHiLo = it)) }
            SwitchRow(stringResource(R.string.show_outlook), s.showOutlook) { onChange(s.copy(showOutlook = it)) }
            SwitchRow(stringResource(R.string.show_gregorian), s.showGregorianDate) { onChange(s.copy(showGregorianDate = it)) }
            SwitchRow(stringResource(R.string.show_hebrew), s.showHebrewDate) { onChange(s.copy(showHebrewDate = it)) }
            SwitchRow(stringResource(R.string.show_holidays), s.showHolidays) { onChange(s.copy(showHolidays = it)) }
            SwitchRow(stringResource(R.string.show_alarm), s.showAlarm) { onChange(s.copy(showAlarm = it)) }
            SwitchRow(stringResource(R.string.show_agenda), s.showAgenda) { onChange(s.copy(showAgenda = it)) }
            SwitchRow(stringResource(R.string.show_world), s.showWorldClocks) { onChange(s.copy(showWorldClocks = it)) }
            SwitchRow(stringResource(R.string.show_sun), s.showSunTimes) { onChange(s.copy(showSunTimes = it)) }
            if (s.showSunTimes) SwitchRow(stringResource(R.string.show_nightfall), s.showNightfall) { onChange(s.copy(showNightfall = it)) }
            SwitchRow(stringResource(R.string.auto_content), s.autoContent) { onChange(s.copy(autoContent = it)) }
            Text(stringResource(R.string.auto_content_hint), style = MaterialTheme.typography.bodySmall)
            SwitchRow(stringResource(R.string.show_timers), s.showTimers) { onChange(s.copy(showTimers = it)) }
            SwitchRow(stringResource(R.string.show_parsha), s.showParsha) { onChange(s.copy(showParsha = it)) }
            SwitchRow(stringResource(R.string.show_omer), s.showOmer) { onChange(s.copy(showOmer = it)) }
            SwitchRow(stringResource(R.string.shabbat_mode), s.shabbatMode) { onChange(s.copy(shabbatMode = it)) }
            Text(stringResource(R.string.shabbat_mode_hint), style = MaterialTheme.typography.bodySmall)
            SwitchRow(stringResource(R.string.show_special_events), s.showSpecialEvents) { onChange(s.copy(showSpecialEvents = it)) }
            if (s.showSpecialEvents) SliderRow(stringResource(R.string.special_events_days), s.specialEventsDays, 1..30, "${s.specialEventsDays}") { onChange(s.copy(specialEventsDays = it)) }
            Text(stringResource(R.string.special_events_hint), style = MaterialTheme.typography.bodySmall)
            SwitchRow(stringResource(R.string.show_shabbat_times), s.showShabbatTimes) { onChange(s.copy(showShabbatTimes = it)) }
            Text(stringResource(R.string.show_shabbat_times_hint), style = MaterialTheme.typography.bodySmall)
            SwitchRow(stringResource(R.string.show_jewish_events), s.showJewishEvents) { onChange(s.copy(showJewishEvents = it)) }
            if (s.showJewishEvents) SliderRow(stringResource(R.string.jewish_events_days), s.jewishEventsDays, 1..14, "${s.jewishEventsDays}") { onChange(s.copy(jewishEventsDays = it)) }
            Text(stringResource(R.string.jewish_events_hint), style = MaterialTheme.typography.bodySmall)
            SwitchRow(stringResource(R.string.weather_warnings), s.weatherWarnings) { on ->
                onChange(s.copy(weatherWarnings = on))
                if (on && !com.clockweather.app.data.Notifier.canPost(ctx)) rainPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            Text(stringResource(R.string.weather_warnings_hint), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.parked_reminder), style = MaterialTheme.typography.titleSmall)
            ChipRow(listOf(0, 1, 2, 4, 8, 12).map { it to (if (it == 0) stringResource(R.string.off) else "$it " + stringResource(R.string.hours_short)) }, { it == s.parkedReminderHours }, { h ->
                onChange(s.copy(parkedReminderHours = h))
                if (h > 0 && !com.clockweather.app.data.Notifier.canPost(ctx)) rainPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            })
            Text(stringResource(R.string.parked_reminder_hint), style = MaterialTheme.typography.bodySmall)
            SwitchRow(stringResource(R.string.rain_alert), s.rainAlert) { on ->
                onChange(s.copy(rainAlert = on))
                if (on && !com.clockweather.app.data.Notifier.canPost(ctx)) rainPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            Text(stringResource(R.string.rain_alert_hint), style = MaterialTheme.typography.bodySmall)
            SwitchRow(stringResource(R.string.quiet_hours), s.quietHoursEnabled) { onChange(s.copy(quietHoursEnabled = it)) }
            if (s.quietHoursEnabled) {
                SliderRow(stringResource(R.string.quiet_from), s.quietFromHour, 0..23, "%02d:00".format(s.quietFromHour)) { onChange(s.copy(quietFromHour = it)) }
                SliderRow(stringResource(R.string.quiet_to), s.quietToHour, 0..23, "%02d:00".format(s.quietToHour)) { onChange(s.copy(quietToHour = it)) }
                Text(stringResource(R.string.quiet_hint), style = MaterialTheme.typography.bodySmall)
            }
            SwitchRow(stringResource(R.string.seasonal_theme), s.seasonalTheme) { onChange(s.copy(seasonalTheme = it)) }
            Text(stringResource(R.string.seasonal_hint), style = MaterialTheme.typography.bodySmall)
            SwitchRow(stringResource(R.string.auto_day_night), s.autoDayNight) { onChange(s.copy(autoDayNight = it)) }
            if (s.autoDayNight) {
                Text(stringResource(R.string.night_palette), style = MaterialTheme.typography.titleSmall)
                ChipRow(Palettes.ALL.map { it.id to (if (hebrew) it.he else it.en) }, { it == s.nightPaletteId }, { onChange(s.copy(nightPaletteId = it)) })
            }
            SwitchRow(stringResource(R.string.show_settings_button), s.showSettingsButton) { onChange(s.copy(showSettingsButton = it)) }
            val weatherApps = remember { listOf("com.google.android.apps.weather" to "Pixel Weather", "com.sec.android.daemonapp" to "Samsung Weather").filter { ctx.packageManager.getLaunchIntentForPackage(it.first) != null } }
            if (weatherApps.isNotEmpty()) {
                Text(stringResource(R.string.weather_tap_app), style = MaterialTheme.typography.titleSmall)
                ChipRow(listOf("" to "ClockWise") + weatherApps, { it == s.weatherAppPackage }, { onChange(s.copy(weatherAppPackage = it)) })
            }
            SwitchRow(stringResource(R.string.show_steps), s.showSteps) { on ->
                onChange(s.copy(showSteps = on))
                if (!on) StepWorker.cancel(ctx)
                else if (!StepSource.supported(ctx)) Unit
                else if (!StepSource.granted(ctx)) stepPermission.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                else { StepWorker.schedule(ctx); Thread { StepSource.refresh(ctx); com.clockweather.app.widget.ClockWidgetProvider.updateAll(ctx) }.start() }
            }
            if (s.showSteps && !StepSource.supported(ctx)) Text(stringResource(R.string.steps_unsupported), style = MaterialTheme.typography.bodySmall)
            SwitchRow(stringResource(R.string.show_air_quality), s.showAirQuality) { on -> onChange(s.copy(showAirQuality = on)); if (on) com.clockweather.app.data.WeatherWorker.refreshNow(ctx) }
            Text(stringResource(R.string.show_air_quality_hint), style = MaterialTheme.typography.bodySmall)
            Text(stringResource(R.string.show_hint), style = MaterialTheme.typography.bodySmall)
        }

        MusicSection(s, onChange)

        PlacesSection(s, onChange)

        SectionCard(stringResource(R.string.sec_clocks), stringResource(R.string.sec_clocks_sum, s.worldClocks.size)) {
            Text(stringResource(R.string.clocks_hint, WidgetSettings.MAX_WORLD_CLOCKS), style = MaterialTheme.typography.bodySmall)
            ChipRow(WorldClock.POPULAR.map { it to it.substringAfterLast('/').replace('_', ' ') }, { id -> s.worldClocks.any { it.zoneId == id } }) { id ->
                val has = s.worldClocks.any { it.zoneId == id }
                val next = if (has) s.worldClocks.filterNot { it.zoneId == id } else s.worldClocks + ClockZoneSetting(id, id.substringAfterLast('/').replace('_', ' '))
                onChange(s.copy(worldClocks = next))
            }
        }

        SectionCard(stringResource(R.string.sec_alarm), stringResource(R.string.sec_alarm_sum, alarmName(s.alarmPackage))) {
            Text(stringResource(R.string.alarm_hint), style = MaterialTheme.typography.bodySmall)
            val seen = remember(s.ignoredAlarmPackages, s.alarmPackage) { AlarmSource.raw(ctx) }
            if (seen == null) Text(stringResource(R.string.alarm_none_detected), style = MaterialTheme.typography.bodyMedium)
            else {
                val whenText = com.clockweather.core.alarm.AlarmIndicator.label(seen, java.time.Instant.now(), java.time.ZoneId.systemDefault(), s.use24h, hebrew)
                Text(stringResource(R.string.alarm_detected, whenText, seen.ownerPackage?.let { alarmName(it) } ?: "?"), style = MaterialTheme.typography.bodyMedium)
                seen.ownerPackage?.let { pkg -> OutlinedButton(onClick = { onChange(s.copy(ignoredAlarmPackages = s.ignoredAlarmPackages + pkg)) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.alarm_ignore_app)) } }
            }
            s.ignoredAlarmPackages.forEach { pkg ->
                OutlinedButton(onClick = { onChange(s.copy(ignoredAlarmPackages = s.ignoredAlarmPackages - pkg)) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.alarm_unignore, alarmName(pkg))) }
            }
            OutlinedButton(onClick = { com.clockweather.app.data.SourceApps.openAlarmApp(ctx) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.alarm_open)) }
            ChipRow(
                listOf("" to stringResource(R.string.alarm_any)) + AlarmSource.KNOWN_PACKAGES.map { it to alarmName(it) },
                { it == s.alarmPackage }, { onChange(s.copy(alarmPackage = it)) },
            )
            SliderRow(stringResource(R.string.alarm_within), s.alarmShowWithinHours, 0..48, if (s.alarmShowWithinHours == 0) stringResource(R.string.always) else "${s.alarmShowWithinHours} h") { onChange(s.copy(alarmShowWithinHours = it)) }
        }

        CalendarSection(s, onChange)

        SectionCard(stringResource(R.string.sec_weather_opts), stringResource(R.string.sec_weather_opts_sum)) {
            SwitchRow(stringResource(R.string.fahrenheit), s.fahrenheit) { onChange(s.copy(fahrenheit = it)) }
            SwitchRow(stringResource(R.string.calm_at_night), s.calmAtNight) { onChange(s.copy(calmAtNight = it)) }
            Text(stringResource(R.string.calm_at_night_hint), style = MaterialTheme.typography.bodySmall)
            SliderRow(stringResource(R.string.steps_goal), s.stepsDailyGoal / 500, 2..60, "%,d".format(s.stepsDailyGoal)) { onChange(s.copy(stepsDailyGoal = it * 500)) }
            SwitchRow(stringResource(R.string.show_parking_row), s.showParkingRow) { onChange(s.copy(showParkingRow = it)) }
            // says exactly why the row is (not) there: the app, its permission, or no active parking
            val parkingState by androidx.compose.runtime.produceState(-3, s.showParkingRow) {
                value = withContext(kotlinx.coroutines.Dispatchers.IO) {
                    when {
                        !com.clockweather.app.data.FindMyCarSource.installed(ctx) -> -2
                        !com.clockweather.app.data.FindMyCarSource.granted(ctx) -> -1
                        else -> com.clockweather.app.data.FindMyCarSource.parked(ctx).size
                    }
                }
            }
            Text(when {
                parkingState == -3 -> ""
                parkingState == -2 -> stringResource(R.string.parking_status_missing)
                parkingState == -1 -> stringResource(R.string.parking_status_permission)
                parkingState == 0 -> stringResource(R.string.parking_status_none)
                else -> stringResource(R.string.parking_status_ok, parkingState)
            }, style = MaterialTheme.typography.bodySmall)
            SwitchRow(stringResource(R.string.show_hourly), s.showHourly) { onChange(s.copy(showHourly = it)) }
            SwitchRow(stringResource(R.string.show_tomorrow), s.showTomorrow) { onChange(s.copy(showTomorrow = it)) }
            SliderRow(stringResource(R.string.rain_threshold), s.rainLikelyFromPct, 10..90, "${s.rainLikelyFromPct}%") { onChange(s.copy(rainLikelyFromPct = it)) }
            SwitchRow(stringResource(R.string.hebrew_sunset), s.rollHebrewAtSunset) { onChange(s.copy(rollHebrewAtSunset = it)) }
            SwitchRow(stringResource(R.string.in_israel), s.inIsrael) { onChange(s.copy(inIsrael = it)) }
        }

        WidgetsSection(s, hebrew, onChange)
        DashboardEditor(s, hebrew, onChange)
        WidgetStatusSection()
        BackupSection(s, onChange)
        PermissionsSection()
        OurAppsSection(hebrew)
        UpdatesSection(hebrew, s, onChange)

        val version = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "" }
        SectionCard(stringResource(R.string.sec_privacy), stringResource(R.string.sec_privacy_sum, version)) {
            Text(stringResource(R.string.privacy_body), style = MaterialTheme.typography.bodyMedium)
        }
        SectionCard(stringResource(R.string.sec_guide), stringResource(R.string.sec_guide_sum)) {
            Button(onClick = { GuidePrefs.setSeen(ctx, false); android.widget.Toast.makeText(ctx, ctx.getString(R.string.guide_again), android.widget.Toast.LENGTH_LONG).show() }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.show_guide)) }
        }
        SectionCard(stringResource(R.string.sec_whats_new), stringResource(R.string.sec_whats_new_sum, version)) {
            Text(stringResource(R.string.whats_new_body), style = MaterialTheme.typography.bodyMedium)
        }
    }
    }
}

internal fun styleName(c: ClockStyle): Int = when (c) {
    ClockStyle.FLIP -> R.string.style_flip
    ClockStyle.DIGITAL -> R.string.style_digital
    ClockStyle.ANALOG -> R.string.style_analog
    ClockStyle.MINIMAL -> R.string.style_minimal
    ClockStyle.POCKET -> R.string.style_pocket
}

@Composable
private fun alarmName(pkg: String): String = when (pkg) {
    "" -> stringResource(R.string.alarm_any)
    "com.smartring.app" -> stringResource(R.string.alarm_smartring)
    "com.google.android.deskclock" -> stringResource(R.string.alarm_google)
    "com.sec.android.app.clockpackage" -> stringResource(R.string.alarm_samsung)
    else -> pkg
}

@Composable
private fun PlacesSection(s: WidgetSettings, onChange: (WidgetSettings) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    val results = remember { mutableStateListOf<OpenMeteo.GeoHit>() }
    val myLocation = stringResource(R.string.my_location)
    val language = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok && s.places.size < WidgetSettings.MAX_PLACES && s.places.none { it.isCurrent }) {
            val p = PlaceSetting("current", myLocation, 0.0, 0.0, isCurrent = true)
            onChange(s.copy(places = s.places + p, activePlaceId = s.activePlaceId ?: p.id))
        }
    }
    SectionCard(stringResource(R.string.sec_places), stringResource(R.string.sec_places_sum, s.places.size, WidgetSettings.MAX_PLACES), startOpen = s.places.isEmpty()) {
        s.places.forEach { p ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = p.id in s.timesPlaceIds, onCheckedChange = { on -> onChange(s.copy(timesPlaceIds = if (on) (s.timesPlaceIds + p.id).distinct().takeLast(3) else s.timesPlaceIds - p.id)) },
                    modifier = Modifier.semantics { contentDescription = ctx.getString(R.string.times_place_cd, p.name) })
                RadioButton(selected = p.id == s.activePlaceId, onClick = { onChange(s.copy(activePlaceId = p.id)) })
                Text(p.name, Modifier.weight(1f).clickable { onChange(s.copy(activePlaceId = p.id)) })
                IconButton(onClick = { onChange(s.copy(places = s.places.filterNot { it.id == p.id })) }, modifier = Modifier.semantics { contentDescription = ctx.getString(R.string.remove) }) {
                    Icon(Icons.Filled.Close, contentDescription = null)
                }
            }
        }
        if (s.places.size < 2) Text(stringResource(R.string.places_parallel_need_two), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        if (s.places.size >= 2) {
            Text(stringResource(R.string.places_parallel), style = MaterialTheme.typography.titleSmall)
            ChipRow((1..minOf(s.places.size, WidgetSettings.MAX_WEATHER_PLACES)).map { it to it.toString() }, { it == s.weatherPlaceCount.coerceAtMost(s.places.size) }, { onChange(s.copy(weatherPlaceCount = it)) })
            Text(stringResource(R.string.places_parallel_hint), style = MaterialTheme.typography.bodySmall)
        }
        if (s.places.size < WidgetSettings.MAX_PLACES) {
            OutlinedTextField(query, { query = it }, label = { Text(stringResource(R.string.search_place)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    searching = true
                    scope.launch {
                        val hits = withContext(Dispatchers.IO) { WeatherRepository.search(query, language) }
                        results.clear(); results.addAll(hits); searching = false
                    }
                },
                enabled = query.trim().length >= 2 && !searching, modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.search)) }
            results.forEach { h ->
                val label = listOfNotNull(h.name, h.admin, h.country).joinToString(", ")
                Text(label, Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable {
                    val id = "p" + (h.lat * 1000).toInt() + "_" + (h.lon * 1000).toInt()
                    onChange(s.copy(places = s.places + PlaceSetting(id, h.name, h.lat, h.lon), activePlaceId = s.activePlaceId ?: id))
                    results.clear(); query = ""
                }.padding(vertical = 12.dp), style = MaterialTheme.typography.bodyLarge)
            }
            if (s.places.none { it.isCurrent }) OutlinedButton(
                onClick = { if (LocationSource.granted(ctx)) permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                modifier = Modifier.heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.use_my_location)) }
        }
    }
}

@Composable
private fun CalendarSection(s: WidgetSettings, onChange: (WidgetSettings) -> Unit) {
    val ctx = LocalContext.current
    var granted by remember { mutableStateOf(CalendarSource.granted(ctx)) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it; if (it) com.clockweather.app.data.CalendarChangeWorker.schedule(ctx) }
    val calendars = remember(granted) { CalendarSource.calendars(ctx) }
    SectionCard(stringResource(R.string.sec_calendar), if (granted) stringResource(R.string.sec_calendar_sum_on, calendars.size) else stringResource(R.string.sec_calendar_sum_off)) {
        Text(stringResource(R.string.calendar_hint), style = MaterialTheme.typography.bodySmall)
        if (!granted) {
            androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.spot_calendar), contentDescription = null, modifier = Modifier.heightIn(max = 110.dp))
            Button(onClick = { permission.launch(Manifest.permission.READ_CALENDAR) }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.allow_calendar)) }
        } else {
            calendars.forEach { cal ->
                val checked = s.agendaCalendarIds.isEmpty() || cal.id in s.agendaCalendarIds
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable {
                    val all = calendars.map { it.id }
                    val cur = if (s.agendaCalendarIds.isEmpty()) all else s.agendaCalendarIds
                    val next = if (checked) cur - cal.id else cur + cal.id
                    onChange(s.copy(agendaCalendarIds = if (next.size == all.size) emptyList() else next))
                }, verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = checked, onCheckedChange = null)
                    Column(Modifier.padding(start = 8.dp)) {
                        Text(cal.name, style = MaterialTheme.typography.bodyLarge)
                        Text(cal.account, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Text(stringResource(R.string.rotate_every), style = MaterialTheme.typography.titleSmall)
            ChipRow(com.clockweather.core.widget.Rotation.ALLOWED.map { it to stringResource(R.string.rotate_sec, it) }, { it == s.agendaRotateSeconds }, { onChange(s.copy(agendaRotateSeconds = it)) })
            Text(
                stringResource(if (com.clockweather.core.widget.Rotation.costsBattery(s.agendaRotateSeconds)) R.string.rotate_battery_warn else R.string.rotate_note),
                style = MaterialTheme.typography.bodySmall,
                color = if (com.clockweather.core.widget.Rotation.costsBattery(s.agendaRotateSeconds)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SliderRow(stringResource(R.string.agenda_warn_min), s.agendaWarnMin, 0..120, if (s.agendaWarnMin == 0) stringResource(R.string.off) else stringResource(R.string.minutes_short, s.agendaWarnMin)) { onChange(s.copy(agendaWarnMin = it)) }
            SliderRow(stringResource(R.string.agenda_red_min), s.agendaNowRedMin, 0..60, if (s.agendaNowRedMin == 0) stringResource(R.string.off) else stringResource(R.string.minutes_short, s.agendaNowRedMin)) { onChange(s.copy(agendaNowRedMin = it)) }
            SliderRow(stringResource(R.string.agenda_hide_min), s.agendaHideAfterMin, 0..720, if (s.agendaHideAfterMin == 0) stringResource(R.string.agenda_hide_never) else stringResource(R.string.minutes_short, s.agendaHideAfterMin)) { onChange(s.copy(agendaHideAfterMin = it)) }
            Text(stringResource(R.string.agenda_colors_note), style = MaterialTheme.typography.bodySmall)
            SwitchRow(stringResource(R.string.include_all_day), s.agendaIncludeAllDay) { onChange(s.copy(agendaIncludeAllDay = it)) }
        }
    }
}

/** The music banner: a hide switch. The song comes from SoundLikeIt through its own permission (Settings -> Permissions), never "Notification access" (Play Protect blocks it). */
@Composable
private fun MusicSection(s: WidgetSettings, onChange: (WidgetSettings) -> Unit) {
    SectionCard(stringResource(R.string.sec_music), stringResource(R.string.sec_music_sum)) {
        SwitchRow(stringResource(R.string.show_music), s.showMusic) { onChange(s.copy(showMusic = it)) }
        Text(stringResource(R.string.music_hint), style = MaterialTheme.typography.bodySmall)
    }
}
