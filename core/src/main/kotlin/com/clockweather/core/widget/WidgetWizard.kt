package com.clockweather.core.widget

/** What an option needs from the phone before it can show anything. The app checks each one (permission or other app) in the wizard. */
enum class Need { LOCATION, CALENDAR, STEPS, SPECIAL_EVENTS_APP, MUSIC_APP, PARKING_APP }

/** One switch of the add-widget wizard. [get] / [set] read and change the working settings; [need] is what must be granted or installed (null = nothing). */
data class WizardOption(
    val id: String, val he: String, val en: String, val need: Need?,
    val get: (WidgetSettings) -> Boolean, val set: (WidgetSettings, Boolean) -> WidgetSettings,
)

/** The size the wizard recommends, in launcher cells, and why. */
data class SizeAdvice(val cellsWide: Int, val cellsHigh: Int, val fitsNow: Boolean, val report: FitReport)

/**
 * Logic of the add-widget wizard (pure, tested; the screens are in :app): which switches make sense for the widget type that was just added,
 * what each one needs, which size fits the chosen content, which widget type would suit the choices best, and how the choices are stored
 * as the widget's own override of the global settings.
 */
object WidgetWizard {
    private val ALL: List<WizardOption> = listOf(
        WizardOption("clock", "שעון", "Clock", null, { it.showClock }, { s, v -> s.copy(showClock = v) }),
        WizardOption("weather", "מזג אוויר", "Weather", Need.LOCATION, { it.showWeather }, { s, v -> s.copy(showWeather = v) }),
        WizardOption("gregorian", "תאריך לועזי", "Gregorian date", null, { it.showGregorianDate }, { s, v -> s.copy(showGregorianDate = v) }),
        WizardOption("hebrew", "תאריך עברי", "Hebrew date", null, { it.showHebrewDate }, { s, v -> s.copy(showHebrewDate = v) }),
        WizardOption("holidays", "חגים ומועדים", "Holidays", null, { it.showHolidays }, { s, v -> s.copy(showHolidays = v) }),
        WizardOption("alarm", "השעון המעורר הבא", "Next alarm", null, { it.showAlarm }, { s, v -> s.copy(showAlarm = v) }),
        WizardOption("agenda", "אירועי היום מהיומן", "Today's calendar events", Need.CALENDAR, { it.showAgenda }, { s, v -> s.copy(showAgenda = v) }),
        WizardOption("sun", "זריחה ושקיעה", "Sunrise and sunset", Need.LOCATION, { it.showSunTimes }, { s, v -> s.copy(showSunTimes = v) }),
        WizardOption("shabbat", "זמני שבת וחג", "Shabbat and holiday times", Need.LOCATION, { it.showShabbatTimes }, { s, v -> s.copy(showShabbatTimes = v) }),
        WizardOption("steps", "צעדים היום", "Steps today", Need.STEPS, { it.showSteps }, { s, v -> s.copy(showSteps = v) }),
        WizardOption("world", "שעונים בעולם", "World clocks", null, { it.showWorldClocks }, { s, v -> s.copy(showWorldClocks = v) }),
        WizardOption("timers", "טיימר וספירה לאחור", "Timers and countdowns", null, { it.showTimers }, { s, v -> s.copy(showTimers = v) }),
        WizardOption("parking", "חניות הרכבים (FindMyCar)", "Parked vehicles (FindMyCar)", Need.PARKING_APP, { it.showParkingRow }, { s, v -> s.copy(showParkingRow = v) }),
        WizardOption("music", "מה מתנגן (SoundLikeIt)", "Now playing (SoundLikeIt)", Need.MUSIC_APP, { it.showMusic }, { s, v -> s.copy(showMusic = v) }),
    )

    /** Only the switches this widget type lets the owner change (a type that forces one on or off, e.g. "Small weather" has no clock switch, does not list it). */
    fun options(kind: WidgetKind): List<WizardOption> {
        if (kind == WidgetKind.STRIP) return emptyList()
        val base = WidgetSettings()
        return ALL.filter { o -> kind.shape(o.set(base, true)).let(o.get) && !kind.shape(o.set(base, false)).let(o.get) }
    }

    /** Does the clock style matter for this type (it shows a clock the owner can restyle)? */
    fun hasClockStyle(kind: WidgetKind): Boolean = kind == WidgetKind.STRIP || kind.shape(WidgetSettings(showClock = true)).showClock

    /** What the currently switched-on options need, without repeats and in a stable order. */
    fun needs(kind: WidgetKind, s: WidgetSettings): List<Need> =
        options(kind).filter { it.get(s) && it.need != null }.mapNotNull { it.need }.distinct()

    /** Typical width of this type in launcher cells (what its picker entry asks for). */
    fun typicalCellsWide(kind: WidgetKind): Int = when (kind) {
        WidgetKind.TILE_CLOCK, WidgetKind.TILE_WEATHER, WidgetKind.TILE_DATE, WidgetKind.TILE_NEXT, WidgetKind.TILE_SUN -> 2
        else -> 4
    }

    fun widthDpFor(cells: Int): Int = cells * 73 - 16

    /** The size that holds everything chosen: the type's typical width, and the smallest height that fits every wanted row. */
    fun recommendSize(kind: WidgetKind, s: WidgetSettings, currentWidthDp: Int, currentHeightDp: Int): SizeAdvice {
        val cw = typicalCellsWide(kind)
        val tall = WidgetFit.analyze(widthDpFor(cw), 900, s, kind)
        val now = WidgetFit.analyze(currentWidthDp, currentHeightDp, s, kind)
        return SizeAdvice(cw, WidgetFit.cellsFor(tall.minHeightDp), now.fits && !now.roomy, now)
    }

    /** The widget type that suits the chosen content best (the same content in a smaller or bigger type), or [current] when it already fits. */
    fun bestKind(current: WidgetKind, s: WidgetSettings): WidgetKind {
        if (current == WidgetKind.STRIP) return current
        val e = current.shape(s)
        val date = e.showGregorianDate || e.showHebrewDate || e.showHolidays
        val agenda = e.showAlarm || e.showAgenda
        val sun = e.showSunTimes || e.showShabbatTimes
        val extras = e.showWorldClocks || e.showSteps || e.showMusic || (e.showTimers) || e.showParkingRow
        val hasAnything = e.showClock || e.showWeather || date || agenda || sun
        if (!hasAnything) return current
        val clockOnly = e.showClock && !e.showWeather && !agenda && !sun && !extras
        return when {
            clockOnly -> WidgetKind.TILE_CLOCK
            e.showClock && e.showWeather && !agenda && !sun && !extras -> WidgetKind.WIDE_CLOCK_WEATHER
            !e.showClock && e.showWeather && !date && !agenda && !sun && !extras -> WidgetKind.TILE_WEATHER
            !e.showClock && !e.showWeather && date && !agenda && !sun && !extras -> WidgetKind.TILE_DATE
            !e.showClock && !e.showWeather && !date && agenda && !sun && !extras -> WidgetKind.TILE_NEXT
            !e.showClock && !e.showWeather && !date && !agenda && sun && !extras -> WidgetKind.TILE_SUN
            else -> if (current.isTile()) WidgetKind.CLASSIC else current
        }.let { if (it == current) current else it }
    }

    private fun WidgetKind.isTile() = this in setOf(WidgetKind.TILE_CLOCK, WidgetKind.TILE_WEATHER, WidgetKind.TILE_DATE, WidgetKind.TILE_NEXT, WidgetKind.TILE_SUN)

    /** The wizard's working settings turned into this widget's own override: only what differs from the global settings is stored. */
    fun toOverride(global: WidgetSettings, chosen: WidgetSettings): WidgetOverride {
        fun <T> d(a: T, b: T): T? = if (a == b) null else a
        return WidgetOverride(
            clockStyle = d(chosen.clockStyle, global.clockStyle), paletteId = d(chosen.paletteId, global.paletteId),
            showClock = d(chosen.showClock, global.showClock), showWeather = d(chosen.showWeather, global.showWeather),
            showGregorianDate = d(chosen.showGregorianDate, global.showGregorianDate), showHebrewDate = d(chosen.showHebrewDate, global.showHebrewDate),
            showHolidays = d(chosen.showHolidays, global.showHolidays), showAlarm = d(chosen.showAlarm, global.showAlarm),
            showAgenda = d(chosen.showAgenda, global.showAgenda), showWorldClocks = d(chosen.showWorldClocks, global.showWorldClocks),
            showSunTimes = d(chosen.showSunTimes, global.showSunTimes), showTimers = d(chosen.showTimers, global.showTimers),
            showShabbatTimes = d(chosen.showShabbatTimes, global.showShabbatTimes), showSteps = d(chosen.showSteps, global.showSteps),
            showParkingRow = d(chosen.showParkingRow, global.showParkingRow), showMusic = d(chosen.showMusic, global.showMusic),
        )
    }
}
