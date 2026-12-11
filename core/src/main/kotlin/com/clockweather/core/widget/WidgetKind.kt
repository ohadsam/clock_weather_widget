package com.clockweather.core.widget

/**
 * The different widgets offered in the launcher's widget picker. Each kind forces some "show" options on or off on top of
 * the user's settings, so one settings screen drives them all (per-widget settings come later, see PLAN batch 6).
 */
enum class WidgetKind(val id: String, val he: String, val en: String) {
    /** The full dashboard: clock + date + weather + alarm + events + clocks + footer, as much as fits. */
    CLASSIC("classic", "לוח מלא", "Full dashboard"),
    /** Only the clock (any style) with the date line. */
    CLOCK("clock", "שעון בלבד", "Clock only"),
    /** Weather first: big weather panel, date, sunrise/sunset. */
    WEATHER("weather", "מזג אוויר", "Weather"),
    /** Today's events first (a list when tall), date and next alarm. */
    AGENDA("agenda", "יומן ושעון מעורר", "Agenda and alarm"),
    /** One wide thin row: time, date and temperature. */
    STRIP("strip", "פס צר", "Slim strip"),
    /** Small square (2x2): the clock and the date line only. */
    TILE_CLOCK("tile_clock", "שעון קטן (2x2)", "Small clock (2x2)"),
    /** Small tile (2x1 / 2x2): the weather panel only. */
    TILE_WEATHER("tile_weather", "מזג אוויר קטן", "Small weather"),
    /** Small tile: Gregorian and Hebrew date with the holiday. */
    TILE_DATE("tile_date", "תאריך עברי ולועזי", "Hebrew and Gregorian date"),
    /** Small tile: next alarm and the next event. */
    TILE_NEXT("tile_next", "מעורר ואירוע הבא", "Next alarm and event"),
    /** Small tile: sunrise, sunset and Shabbat times. */
    TILE_SUN("tile_sun", "שקיעה וזמני שבת", "Sun and Shabbat times"),
    /** Wide (4x2): the clock, the date and the weather panel. */
    WIDE_CLOCK_WEATHER("wide_clock_weather", "שעון ומזג אוויר (4x2)", "Clock and weather (4x2)");

    fun shape(s: WidgetSettings): WidgetSettings = when (this) {
        CLASSIC -> s
        CLOCK -> s.copy(showClock = true, showWeather = false, showAgenda = false, showMusic = false, showWorldClocks = false, showAlarm = false, showSteps = false, showSunTimes = false)
        WEATHER -> s.copy(showClock = false, showWeather = true, showAgenda = false, showMusic = false, showWorldClocks = false, showAlarm = false)
        AGENDA -> s.copy(showClock = false, showWeather = false, showAgenda = true, showWorldClocks = false, showSunTimes = false, showSteps = false)
        STRIP -> s
        TILE_CLOCK -> s.copy(showClock = true, showWeather = false, showAgenda = false, showMusic = false, showWorldClocks = false, showAlarm = false, showSteps = false, showSunTimes = false, showShabbatTimes = false, showTimers = false, showParkingRow = false, showHebrewDate = false, showHolidays = false)
        TILE_WEATHER -> s.copy(showClock = false, showWeather = true, showHourly = false, showAgenda = false, showMusic = false, showWorldClocks = false, showAlarm = false, showSteps = false, showSunTimes = false, showShabbatTimes = false, showTimers = false, showParkingRow = false, showGregorianDate = false, showHebrewDate = false, showHolidays = false)
        TILE_DATE -> s.copy(showClock = false, showWeather = false, showAgenda = false, showMusic = false, showWorldClocks = false, showAlarm = false, showSteps = false, showSunTimes = false, showShabbatTimes = false, showTimers = false, showParkingRow = false, showGregorianDate = true, showHebrewDate = true, showHolidays = true)
        TILE_NEXT -> s.copy(showClock = false, showWeather = false, showAgenda = true, showMusic = false, showWorldClocks = false, showAlarm = true, showSteps = false, showSunTimes = false, showShabbatTimes = false, showTimers = false, showParkingRow = false, showGregorianDate = false, showHebrewDate = false, showHolidays = false)
        TILE_SUN -> s.copy(showClock = false, showWeather = false, showAgenda = false, showMusic = false, showWorldClocks = false, showAlarm = false, showSteps = false, showSunTimes = true, showShabbatTimes = true, showTimers = false, showParkingRow = false, showGregorianDate = false, showHebrewDate = false, showHolidays = false)
        WIDE_CLOCK_WEATHER -> s.copy(showClock = true, showWeather = true, showAgenda = false, showMusic = false, showWorldClocks = false, showAlarm = false, showSteps = false, showSunTimes = false, showShabbatTimes = false, showTimers = false, showParkingRow = false)
    }

    /** The next bigger kind that holds more of what the owner asked for (null when this is already the full dashboard). */
    fun upgrade(): WidgetKind? = when (this) {
        TILE_CLOCK -> WIDE_CLOCK_WEATHER
        TILE_WEATHER, TILE_DATE, TILE_NEXT, TILE_SUN -> CLASSIC
        WIDE_CLOCK_WEATHER, CLOCK, WEATHER, AGENDA -> CLASSIC
        STRIP -> CLOCK
        CLASSIC -> null
    }
}

/** One-tap looks. They change only the look, never places, clocks, alarm app or calendars. */
enum class Preset(val id: String, val he: String, val en: String) {
    CLASSIC_HTC("classic_htc", "קלאסי", "Classic"),
    FROSTED("frosted", "זכוכית חלבית", "Frosted glass"),
    NIGHT_STAND("night_stand", "שולחן ליל", "Night stand"),
    MINIMAL("minimal", "מינימלי", "Minimal"),
    SUNSET_ANALOG("sunset_analog", "שקיעה אנלוגי", "Sunset analog"),
    SHABBAT_CALM("shabbat_calm", "שבת רגועה", "Shabbat calm"),
    POCKET_GOLD("pocket_gold", "שעון כיס זהב", "Gold pocket watch"),
    HIGH_CONTRAST("high_contrast", "ניגודיות גבוהה", "High contrast"),
    BIG_TEXT("big_text", "כתב גדול", "Big text");

    fun apply(s: WidgetSettings): WidgetSettings = when (this) {
        CLASSIC_HTC -> s.copy(clockStyle = ClockStyle.FLIP, paletteId = "classic_white", backgroundAlphaPct = 0, panelAlphaPct = 75, cornerRadiusDp = 18, scalePct = 100, calmAnimations = false)
        FROSTED -> s.copy(clockStyle = ClockStyle.DIGITAL, paletteId = "ocean", backgroundAlphaPct = 35, panelAlphaPct = 45, cornerRadiusDp = 28, scalePct = 100, calmAnimations = false)
        NIGHT_STAND -> s.copy(clockStyle = ClockStyle.FLIP, paletteId = "midnight", backgroundAlphaPct = 80, panelAlphaPct = 90, cornerRadiusDp = 24, scalePct = 110, calmAnimations = false)
        MINIMAL -> s.copy(clockStyle = ClockStyle.MINIMAL, paletteId = "graphite", backgroundAlphaPct = 0, panelAlphaPct = 0, cornerRadiusDp = 12, scalePct = 90, showWorldClocks = false, showSunTimes = false, showAgenda = false)
        SUNSET_ANALOG -> s.copy(clockStyle = ClockStyle.ANALOG, paletteId = "sunset", backgroundAlphaPct = 15, panelAlphaPct = 60, cornerRadiusDp = 30, scalePct = 100, calmAnimations = false)
        POCKET_GOLD -> s.copy(clockStyle = ClockStyle.POCKET, paletteId = "sand", backgroundAlphaPct = 0, panelAlphaPct = 70, cornerRadiusDp = 20, scalePct = 100, calmAnimations = false)
        HIGH_CONTRAST -> s.copy(clockStyle = ClockStyle.DIGITAL, paletteId = "graphite", backgroundAlphaPct = 85, panelAlphaPct = 100, cornerRadiusDp = 12, scalePct = 110, calmAnimations = true, showWorldClocks = false)
        BIG_TEXT -> s.copy(clockStyle = ClockStyle.DIGITAL, paletteId = "classic_white", backgroundAlphaPct = 60, panelAlphaPct = 90, cornerRadiusDp = 20, scalePct = 150, calmAnimations = true, showWorldClocks = false, showSunTimes = false, showAgenda = false)
        SHABBAT_CALM -> s.copy(clockStyle = ClockStyle.DIGITAL, paletteId = "sand", backgroundAlphaPct = 20, panelAlphaPct = 70, cornerRadiusDp = 20, scalePct = 100, calmAnimations = true, showHolidays = true, showHebrewDate = true, showSunTimes = true)
    }
}
