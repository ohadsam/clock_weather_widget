package com.clockweather.app.ui

import android.content.Context
import com.clockweather.core.dashboard.DashTile
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.clockweather.core.search.SearchText

/** Where a search result leads. */
sealed class SearchAction {
    /** Opens Settings with this section expanded and scrolled into view (the section's title text). */
    data class Section(val title: String) : SearchAction()
    data class Tile(val tile: DashTile) : SearchAction()
    /** A whole screen: "weather", "map", "bedside" or "settings". */
    data class Screen(val name: String) : SearchAction()
}

data class SearchItem(val title: String, val where: String, val action: SearchAction, val extra: String = "")

/** Set by the search screen; the matching [SectionCard] opens itself and scrolls into view once. */
object SearchNav {
    /** Set by the Home update banner: the Updates section checks, downloads and offers the install by itself when it opens. */
    var autoUpdate: Boolean = false
    var pending by androidx.compose.runtime.mutableStateOf<String?>(null)
}

/**
 * Everything findable in the app: every setting row (label + its section), every settings section, every dashboard card and the main screens.
 * [LABELS] is checked against the UI sources by a hygiene test, so a new option cannot be forgotten here.
 */
object SearchIndex {
    /** string resource name of an option's label -> string resource name of the settings section that holds it. */
    val LABELS: List<Pair<String, String>> = listOf(
        "diag_title" to "sec_health",
        "diag_copy" to "sec_health",
        "diag_share" to "sec_health",
        "diag_clear" to "sec_health",
        "health_repair" to "sec_health",
        "health_hint" to "sec_health",
        "alarm_open" to "sec_alarm",
        "alarm_hint" to "sec_alarm",
        "bedside_look_night" to "sec_bedside",
        "bedside_look_desk" to "sec_bedside",
        "bedside_try_night" to "sec_bedside",
        "bedside_try_desk" to "sec_bedside",
        "bg_gradient" to "sec_look",
        "card_color" to "sec_look",
        "themes_hint" to "sec_look",
        "text_color_reset" to "sec_look",
        "allow_calendar" to "sec_calendar",
        "calendar_hint" to "sec_calendar",
        "use_my_location" to "sec_places",
        "guide_again" to "sec_guide",
        "show_guide" to "sec_guide",
        "privacy_body" to "sec_privacy",
        "quiet_hint" to "sec_show",
        "shabbat_mode_hint" to "sec_show",
        "perm_battery" to "sec_permissions",
        "weekly_backup" to "sec_backup",
        "themes_gallery" to "sec_look",
        "pocket_metal" to "sec_look",
        "presets" to "sec_look",
        "number_font" to "sec_look",
        "palette" to "sec_look",
        "bg_transparency" to "sec_look",
        "text_size" to "sec_look",
        "text_color" to "sec_look",
        "text_font" to "sec_look",
        "text_color_each" to "sec_look",
        "text_plate" to "sec_look",
        "golden_clock" to "sec_look",
        "clock_face" to "sec_look",
        "clock_hands" to "sec_look",
        "dial_art" to "sec_look",
        "rotate_every" to "sec_calendar",
        "agenda_warn_min" to "sec_calendar",
        "agenda_red_min" to "sec_calendar",
        "agenda_hide_min" to "sec_calendar",
        "bedside_look" to "sec_bedside",
        "bedside_items" to "sec_bedside",
        "show_bedside_button" to "sec_bedside",
        "digital_style" to "sec_look",
        "panel_opacity" to "sec_look",
        "corner_radius" to "sec_look",
        "clock_size" to "sec_look",
        "use_24h" to "sec_look",
        "calm_animations" to "sec_look",
        "native_clock" to "sec_look",
        "animate_weather" to "sec_look",
        "widget_language" to "sec_look",
        "show_clock" to "sec_show",
        "show_weather" to "sec_show",
        "show_hilo" to "sec_show",
        "show_outlook" to "sec_show",
        "show_gregorian" to "sec_show",
        "show_hebrew" to "sec_show",
        "show_holidays" to "sec_show",
        "show_alarm" to "sec_show",
        "show_agenda" to "sec_show",
        "show_world" to "sec_show",
        "show_sun" to "sec_show",
        "show_nightfall" to "sec_show",
        "auto_content" to "sec_show",
        "show_timers" to "sec_show",
        "show_parsha" to "sec_show",
        "show_omer" to "sec_show",
        "shabbat_mode" to "sec_show",
        "show_special_events" to "sec_show",
        "special_events_days" to "sec_show",
        "show_shabbat_times" to "sec_show",
        "show_jewish_events" to "sec_show",
        "jewish_events_days" to "sec_show",
        "weather_warnings" to "sec_show",
        "parked_reminder" to "sec_show",
        "rain_alert" to "sec_show",
        "quiet_hours" to "sec_show",
        "quiet_from" to "sec_show",
        "quiet_to" to "sec_show",
        "seasonal_theme" to "sec_show",
        "auto_day_night" to "sec_show",
        "night_palette" to "sec_show",
        "show_settings_button" to "sec_show",
        "weather_tap_app" to "sec_show",
        "show_steps" to "sec_show",
        "show_air_quality" to "sec_show",
        "alarm_within" to "sec_alarm",
        "fahrenheit" to "sec_weather_opts",
        "calm_at_night" to "sec_weather_opts",
        "steps_goal" to "sec_weather_opts",
        "show_parking_row" to "sec_weather_opts",
        "show_hourly" to "sec_weather_opts",
        "show_tomorrow" to "sec_weather_opts",
        "rain_threshold" to "sec_weather_opts",
        "hebrew_sunset" to "sec_weather_opts",
        "in_israel" to "sec_weather_opts",
        "places_parallel" to "sec_places",
        "include_all_day" to "sec_calendar",
        "show_music" to "sec_music",
        "auto_update_check" to "sec_updates",
        "share_title" to "sec_updates",
        "clock_style" to "sec_widgets",
        "palette" to "sec_widgets",
        "number_font" to "sec_widgets",
        "places_parallel" to "sec_widgets",
        "show_tomorrow" to "sec_widgets",
        "bg_transparency" to "sec_widgets",
        "show_clock" to "sec_widgets",
        "show_weather" to "sec_widgets",
        "show_gregorian" to "sec_widgets",
        "show_hebrew" to "sec_widgets",
        "show_holidays" to "sec_widgets",
        "show_alarm" to "sec_widgets",
        "show_agenda" to "sec_widgets",
        "show_world" to "sec_widgets",
        "show_sun" to "sec_widgets",
        "show_timers" to "sec_widgets",
        "show_settings_button" to "sec_widgets"
    )

    val SECTIONS = listOf("sec_look", "sec_bedside", "sec_show", "sec_places", "sec_clocks", "sec_alarm", "sec_weather_opts", "sec_calendar", "sec_music", "sec_widgets", "sec_dashboard", "sec_backup", "sec_permissions", "sec_apps", "sec_updates", "sec_health", "sec_privacy", "sec_guide", "sec_whats_new")

    private fun str(ctx: Context, name: String): String? = ctx.resources.getIdentifier(name, "string", ctx.packageName).takeIf { it != 0 }?.let { ctx.getString(it) }

    fun build(ctx: Context, hebrew: Boolean): List<SearchItem> {
        val sectionTitles = SECTIONS.associateWith { str(ctx, it) ?: it }
        val items = ArrayList<SearchItem>()
        for (sec in SECTIONS) {
            val title = sectionTitles.getValue(sec)
            items += SearchItem(title, ctx.getString(com.clockweather.app.R.string.search_in_settings), SearchAction.Section(title), str(ctx, sec + "_sum").orEmpty().replace(Regex("%\\d\\$[sd]"), ""))
        }
        for ((label, sec) in LABELS) {
            val t = str(ctx, label) ?: continue
            items += SearchItem(t, ctx.getString(com.clockweather.app.R.string.search_in_settings) + " › " + sectionTitles.getValue(sec), SearchAction.Section(sectionTitles.getValue(sec)))
        }
        for (tile in DashTile.values()) items += SearchItem(if (hebrew) tile.he else tile.en, ctx.getString(com.clockweather.app.R.string.search_card), SearchAction.Tile(tile), if (hebrew) tile.en else tile.he)
        val screens = listOf("weather" to com.clockweather.app.R.string.search_screen_weather, "map" to com.clockweather.app.R.string.search_screen_map, "bedside" to com.clockweather.app.R.string.search_screen_bedside, "settings" to com.clockweather.app.R.string.settings)
        for ((name, res) in screens) items += SearchItem(ctx.getString(res), ctx.getString(com.clockweather.app.R.string.search_screen), SearchAction.Screen(name))
        return items.distinctBy { it.title + it.where }
    }

    fun find(items: List<SearchItem>, query: String): List<SearchItem> =
        items.map { it to SearchText.score(query, it.title, it.where + " " + it.extra) }.filter { it.second > 0 }.sortedByDescending { it.second }.map { it.first }.take(40)
}
