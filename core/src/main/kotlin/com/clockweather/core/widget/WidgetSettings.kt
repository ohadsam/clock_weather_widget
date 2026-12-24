package com.clockweather.core.widget

import com.clockweather.core.clock.ClockZone
import com.clockweather.core.text.Untrusted
import com.clockweather.core.weather.Place
import com.clockweather.core.weather.PlaceIds
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** FLIP and DIGITAL are digital clocks (digits); ANALOG is a plain hands dial; POCKET is the golden pocket watch (owner, 2026-11-19). */
enum class ClockStyle { FLIP, DIGITAL, ANALOG, MINIMAL, POCKET }

/** Metal of the pocket watch; [suffix] picks the painted art (`pw_case<suffix>`, `pw_open_<dial><suffix>`). */
enum class PocketMetal(val id: String, val suffix: String, val he: String, val en: String) {
    GOLD("gold", "", "זהב", "Gold"), SILVER("silver", "_silver", "כסף", "Silver"), ROSE("rose", "_rose", "זהב ורוד", "Rose gold");

    companion object { fun byId(id: String): PocketMetal = values().firstOrNull { it.id == id } ?: GOLD }
}

/** Everything the owner can change about the widget. Every field has a default; unknown or bad stored values are repaired by [sanitized]. */
@Serializable
data class PlaceSetting(val id: String, val name: String, val lat: Double, val lon: Double, val isCurrent: Boolean = false) {
    fun toPlace() = Place(id, name, lat, lon, "auto", isCurrent)
}

@Serializable
data class WidgetSettings(
    val version: Int = VERSION,
    val clockStyle: ClockStyle = ClockStyle.FLIP,
    val paletteId: String = "classic_white",
    /** Colour of the flip cards themselves ([CardColors] id), independent of the palette and of seasonal / night looks; `auto` = the palette's own. */
    val cardColor: String = "auto",
    /** [PocketMetal.id], used by the pocket-watch style only. */
    val pocketMetal: String = "gold",
    /** Plate behind everything: 0 = fully transparent (default, the owner's request). */
    val backgroundAlphaPct: Int = 0,
    /** Id of a [BackgroundGradients] entry painted behind the widget instead of the flat panel colour (`none` = flat). */
    val backgroundGradient: String = "none",
    /** Plate of the weather/info panel under the clock. */
    val panelAlphaPct: Int = 75,
    val cornerRadiusDp: Int = 18,
    /** Extra scale on top of the automatic fit to the widget size. */
    val scalePct: Int = 100,
    val use24h: Boolean = true,
    val showAmPm: Boolean = true,
    val showClock: Boolean = true,
    val showWeather: Boolean = true,
    val showHiLo: Boolean = true,
    /** Large widgets: a row with the next six hours (icon, temperature, rain chance bar) under the weather panel. */
    val showHourly: Boolean = false,
    /** Shabbat / holiday candle lighting and end, and fast start and end, as a row of the widget (only while they apply). */
    val showShabbatTimes: Boolean = true,
    /** Saved places whose Shabbat / fast times are shown; empty = the active place only. At most 3. */
    val timesPlaceIds: List<String> = emptyList(),
    val showOutlook: Boolean = true,
    val showGregorianDate: Boolean = true,
    val showHebrewDate: Boolean = true,
    val showHolidays: Boolean = true,
    val showAlarm: Boolean = true,
    val showAgenda: Boolean = true,
    /** The small now-playing banner for the owner's music app (OS Music); shown only while that app is active. */
    val showMusic: Boolean = true,
    val showWorldClocks: Boolean = true,
    val showSteps: Boolean = false,
    /** Daily step goal for the weekly ring and the streak on the steps card. */
    val stepsDailyGoal: Int = 8000,
    val showAirQuality: Boolean = false,
    val showSunTimes: Boolean = true,
    /** Nightfall (tzeit) and, on a Shabbat / Yom Tov eve, candle lighting, next to the sun times. Needs [showSunTimes]. */
    val showNightfall: Boolean = true,
    val fahrenheit: Boolean = false,
    val rainLikelyFromPct: Int = 50,
    val rollHebrewAtSunset: Boolean = true,
    val inIsrael: Boolean = true,
    /** "system", "he" or "en". */
    val language: String = "system",
    val calmAnimations: Boolean = false,
    /** Play the weather illustration loop (1.5 s) on every minute tick while the screen is on. */
    val animateWeather: Boolean = true,
    val places: List<PlaceSetting> = emptyList(),
    /** Extra places around the world, shown with their weather and local time on the dashboard (not used by the widget). */
    val worldPlaces: List<PlaceSetting> = emptyList(),
    val activePlaceId: String? = null,
    val worldClocks: List<ClockZoneSetting> = emptyList(),
    /** Package whose next alarm is shown; empty = any alarm app (the system's next alarm). */
    val alarmPackage: String = "",
    val alarmShowWithinHours: Int = 24,
    val agendaCalendarIds: List<Long> = emptyList(),
    /** Small gear in the widget corner that opens the app settings. */
    val showSettingsButton: Boolean = true,
    /** [BedsideButtons]: which small buttons the widget corner shows (next to the gear): night clock, desk clock, both or none. */
    val bedsideButtons: String = BedsideButtons.NIGHT,
    /** Festive palette on the holiday itself ([Season]). */
    val seasonalTheme: Boolean = false,
    /** At night (after sunset) use [nightPaletteId] instead of the chosen palette. */
    val autoDayNight: Boolean = false,
    val nightPaletteId: String = "midnight",
    /** Smart content: the widget and the dashboard show what matters now and drop what is empty ([com.clockweather.core.auto.AutoContent]). */
    val autoContent: Boolean = false,
    /** Show an active stopwatch / countdown as a row in the widget. */
    val showTimers: Boolean = true,
    /** Date line: the weekly Torah portion on Friday and Shabbat. */
    val showParsha: Boolean = true,
    /** Date line: the Omer count during the Omer. */
    val showOmer: Boolean = true,
    /** From candle lighting to nightfall: calm look, no animations, no alerts. */
    val shabbatMode: Boolean = false,
    /** Birthdays / anniversaries / special events from the Special Events app's device calendar: nearest one in the widget row, a card on the dashboard. */
    val showSpecialEvents: Boolean = true,
    /** The widget row shows a special event only when it is at most this many days away. */
    val specialEventsDays: Int = 7,
    /** DERIVED, never stored by the user: the app sets it from the timer state so the layout plan reserves the row. */
    val timerRowActive: Boolean = false,
    /** DERIVED like [timerRowActive]: the app sets it while the music app is playing so the layout plan reserves the banner row. */
    val musicRowActive: Boolean = false,
    /** DERIVED: set by the app while Shabbat / fast times apply, so the layout plan reserves the row. */
    val timesRowActive: Boolean = false,
    /** DERIVED: set by the app while FindMyCar reports an active parking, so the layout plan reserves the row. */
    val parkingRowActive: Boolean = false,
    /** A row in the widget with the vehicles that are parked right now (from FindMyCar; needs its permission). */
    val showParkingRow: Boolean = true,
    /** Notify when rain is about to start at the active place (opt-in; needs the notification permission). */
    val rainAlert: Boolean = false,
    /** Quiet hours: no animations and no alerts between these hours. */
    val quietHoursEnabled: Boolean = false,
    val quietFromHour: Int = 23,
    val quietToHour: Int = 7,
    /** Weather app opened by a tap on the weather; empty = the weather screen of this app. */
    val weatherAppPackage: String = "",
    /** Per placed widget (key = appWidgetId as text): what that widget changes compared with these global settings. */
    val perWidget: Map<String, WidgetOverride> = emptyMap(),
    /** In-app dashboard: card order and hidden cards ([com.clockweather.core.dashboard.DashTile] ids); empty = defaults. */
    val dashboardOrder: List<String> = emptyList(),
    val dashboardHidden: List<String> = emptyList(),
    val agendaRotateSeconds: Int = Rotation.DEFAULT_SEC,
    val agendaIncludeAllDay: Boolean = true,
    /** Minutes before a calendar reminder when its text turns yellow (0 = never). */
    val agendaWarnMin: Int = 15,
    /** Minutes from its start during which a calendar reminder is red (0 = never). */
    val agendaNowRedMin: Int = 30,
    /** Minutes after its start when a timed reminder is hidden (0 = keep until it ends). */
    val agendaHideAfterMin: Int = 120,
    /** How many saved places the widget's weather panel shows side by side (1..3; the active place first, then the next saved ones). */
    val weatherPlaceCount: Int = 1,
    /** A small "tomorrow" line (high/low) in the weather panel. */
    val showTomorrow: Boolean = false,
    /** [NumberFont.id]: typeface of the clock digits and temperatures. */
    val numberFont: String = "default",
    /** Check for a new ClockWise version once a day and say so (notification when allowed, banner in the app). */
    val autoUpdateCheck: Boolean = true,
    /** Alarm apps whose alarm is never shown (for example one that keeps a permanent 00:00 alarm registered). */
    val ignoredAlarmPackages: List<String> = emptyList(),
    /** Widget date line: the next Jewish special day (Rosh Chodesh, fast, holiday...) when it is at most [jewishEventsDays] days away. */
    val showJewishEvents: Boolean = true,
    val jewishEventsDays: Int = 3,
    /** Notify once a day about heat / strong wind / high UV at the active place (opt-in, needs the notification permission). */
    val weatherWarnings: Boolean = false,
    /** After sunset the widget stops animating (a quiet night look; the dim palette is [autoDayNight]). */
    val calmAtNight: Boolean = false,
    /** The time is a real system TextClock (updated by the launcher itself, exact to the second) for the plain digital and minimal looks; the picture clock stays the default. */
    val nativeClock: Boolean = false,
    /** Write a backup file to Downloads once a week (no storage permission: Android 10+ only). */
    val weeklyBackup: Boolean = false,
    /** Notify once when a vehicle (from FindMyCar) has been parked this many hours; 0 = off. */
    val parkedReminderHours: Int = 0,
    /** Text that sits straight on the wallpaper (date, alarm, sun times...): colour auto (palette) / light / dark / gold, and an optional soft plate behind it (0 = none). */
    val textColor: String = "auto",
    val textPlatePct: Int = 0,
    /** Size of that text: 70..160 % of the default. */
    val textScalePct: Int = 100,
    /** Font family of those text lines ([NumberFont] ids are reused: system families only). */
    val textFont: String = "default",
    /** Colour per line, key = one of [TEXT_ELEMENTS], value one of [TEXT_COLORS]; a line without an entry follows [textColor]. */
    val elementColors: Map<String, String> = emptyMap(),
    /** With the digital clock: a small analog pocket watch beside the time. */
    val goldenClock: Boolean = false,
    /** [AnalogFace.id]: dial of the analog clock. */
    val analogFace: String = "classic",
    /** [AnalogHands.id]: hands of the analog clock. */
    val analogHands: String = "round",
    /** [DialArt.id]: painted dial background of the analog clock. */
    val dialArt: String = "none",
    /** [BedsideLook.id]: the look of the bedside / desk screen. */
    val bedsideLook: String = BedsideLooks.DEFAULT,
    /** [BedsideLook.id] of a desk look: the look of desk mode (night mode uses [bedsideLook]). */
    val deskLook: String = BedsideLooks.DESK_DEFAULT,
    /** Comma list of [BedsideItem.id] the bedside screen shows (default: temperature, high/low, date, alarm). */
    val bedsideItems: String = "temp,hilo,date,alarm",
    /** [DigitalStyle.id]: layout of the digital clock. */
    val digitalStyle: String = "thin",
) {
    fun sanitized(): WidgetSettings {
        val cleanPlaces = places.asSequence()
            .filter { it.lat in -90.0..90.0 && it.lon in -180.0..180.0 }
            .map { it.copy(id = Untrusted.clean(it.id, 40), name = Untrusted.clean(it.name, 60)) }
            .filter { it.id.isNotEmpty() && it.name.isNotEmpty() }
            .distinctBy { it.id }.take(MAX_PLACES).toList()
        val zones = worldClocks.asSequence()
            .filter { com.clockweather.core.clock.WorldClock.validZone(it.zoneId) != null }
            .map { it.copy(label = Untrusted.clean(it.label, 24)) }
            .distinctBy { it.zoneId }.take(MAX_WORLD_CLOCKS).toList()
        return copy(
            version = VERSION,
            paletteId = if (Palettes.byId(paletteId) != null) paletteId else Palettes.DEFAULT.id,
            cardColor = if (CardColors.byId(cardColor) != null) cardColor else CardColors.AUTO,
            pocketMetal = PocketMetal.byId(pocketMetal).id,
            backgroundAlphaPct = backgroundAlphaPct.coerceIn(0, 100),
            backgroundGradient = if (BackgroundGradients.byId(backgroundGradient) != null) backgroundGradient else BackgroundGradients.NONE,
            panelAlphaPct = panelAlphaPct.coerceIn(0, 100),
            cornerRadiusDp = cornerRadiusDp.coerceIn(0, 36),
            scalePct = scalePct.coerceIn(50, 150),
            rainLikelyFromPct = rainLikelyFromPct.coerceIn(10, 90),
            language = if (language in setOf("system", "he", "en")) language else "system",
            places = cleanPlaces,
            worldPlaces = worldPlaces.asSequence().filter { it.lat in -90.0..90.0 && it.lon in -180.0..180.0 }.map { it.copy(name = Untrusted.clean(it.name, 60).ifEmpty { PlaceIds.coordLabel(it.lat, it.lon) }, isCurrent = false) }
                .filter { w -> cleanPlaces.none { it.id == w.id } }.distinctBy { it.id }.take(MAX_WORLD_PLACES).toList(),
            activePlaceId = activePlaceId?.takeIf { id -> cleanPlaces.any { it.id == id } } ?: cleanPlaces.firstOrNull()?.id,
            worldClocks = zones,
            alarmPackage = alarmPackage.take(200).filter { it.isLetterOrDigit() || it == '.' || it == '_' },
            alarmShowWithinHours = alarmShowWithinHours.coerceIn(0, 168),
            agendaCalendarIds = agendaCalendarIds.take(40),
            timerRowActive = false,
            musicRowActive = false,
            timesRowActive = false,
            parkingRowActive = false,
            timesPlaceIds = timesPlaceIds.distinct().filter { id -> places.any { it.id == id } }.take(3),
            specialEventsDays = specialEventsDays.coerceIn(1, 30),
            perWidget = perWidget.filter { (k, v) -> k.toIntOrNull() != null && !v.isEmpty }.entries.take(MAX_WIDGETS).associate { it.key to it.value },
            nightPaletteId = if (Palettes.byId(nightPaletteId) != null) nightPaletteId else "midnight",
            quietFromHour = quietFromHour.coerceIn(0, 23),
            quietToHour = quietToHour.coerceIn(0, 23),
            weatherAppPackage = weatherAppPackage.take(200).filter { it.isLetterOrDigit() || it == '.' || it == '_' },
            dashboardOrder = dashboardOrder.filter { com.clockweather.core.dashboard.DashTile.byId(it) != null }.distinct(),
            dashboardHidden = dashboardHidden.filter { com.clockweather.core.dashboard.DashTile.byId(it) != null }.distinct(),
            agendaRotateSeconds = Rotation.valid(agendaRotateSeconds),
            agendaWarnMin = agendaWarnMin.coerceIn(0, 120),
            agendaNowRedMin = agendaNowRedMin.coerceIn(0, 60),
            agendaHideAfterMin = agendaHideAfterMin.coerceIn(0, 720),
            weatherPlaceCount = weatherPlaceCount.coerceIn(1, MAX_WEATHER_PLACES),
            jewishEventsDays = jewishEventsDays.coerceIn(1, 14),
            textColor = if (textColor in TEXT_COLORS) textColor else "auto",
            textPlatePct = textPlatePct.coerceIn(0, 100),
            textScalePct = textScalePct.coerceIn(70, 160),
            textFont = NumberFont.byId(textFont).id,
            analogFace = AnalogFace.byId(analogFace).id,
            analogHands = AnalogHands.byId(analogHands).id,
            dialArt = DialArt.byId(dialArt).id,
            // before 0.23.0 bedsideLook held either kind: a desk look there moves to deskLook
            bedsideLook = BedsideLooks.validNight(bedsideLook),
            deskLook = BedsideLooks.byId(bedsideLook).let { if (!it.night) it.id else BedsideLooks.validDesk(deskLook) },
            bedsideButtons = BedsideButtons.valid(bedsideButtons),
            bedsideItems = BedsideItem.parse(bedsideItems).joinToString(",") { it.id },
            digitalStyle = DigitalStyle.byId(digitalStyle).id,
            elementColors = elementColors.filter { (k, v) -> k in TEXT_ELEMENTS && v in TEXT_COLORS }.toMap(),
            stepsDailyGoal = stepsDailyGoal.coerceIn(1000, 30000),
            parkedReminderHours = parkedReminderHours.coerceIn(0, 48),
            numberFont = NumberFont.byId(numberFont).id,
            ignoredAlarmPackages = ignoredAlarmPackages.map { p -> p.take(200).filter { it.isLetterOrDigit() || it == '.' || it == '_' } }.filter { it.isNotEmpty() }.distinct().take(10),
        )
    }

    /** The settings one placed widget really uses: the global ones with that widget's own overrides on top. */
    fun forWidget(appWidgetId: Int?): WidgetSettings = appWidgetId?.let { perWidget[it.toString()] }?.applyTo(this) ?: this

    fun clockZones(): List<ClockZone> = worldClocks.map { ClockZone(it.zoneId, it.label) }

    companion object {
        const val VERSION = 1
        const val MAX_PLACES = 4
        const val MAX_WORLD_CLOCKS = 3
        val TEXT_ELEMENTS = listOf("date", "alarm", "timers", "world", "times", "footer")
        val TEXT_COLORS = listOf("auto", "light", "dark", "gold", "sky", "mint", "rose")
        const val MAX_WEATHER_PLACES = 3
        const val MAX_WORLD_PLACES = 10
        const val MAX_WIDGETS = 30
        const val MAX_JSON_BYTES = 64 * 1024

        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; coerceInputValues = true }

        fun encode(s: WidgetSettings): String = json.encodeToString(serializer(), s.sanitized())

        /** Never throws: an empty, huge or corrupt string gives the defaults. */
        fun decode(raw: String?): WidgetSettings {
            if (raw.isNullOrBlank() || raw.length > MAX_JSON_BYTES) return WidgetSettings().sanitized()
            return runCatching { json.decodeFromString(serializer(), raw).sanitized() }.getOrElse { WidgetSettings().sanitized() }
        }
    }
}

@Serializable
data class ClockZoneSetting(val zoneId: String, val label: String)
