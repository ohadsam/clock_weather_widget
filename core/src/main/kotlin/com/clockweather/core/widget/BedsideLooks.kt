package com.clockweather.core.widget

/** How the time is drawn on the bedside / desk screen. */
enum class BedsideLayout { BIG, SPLIT, CARDS, ANALOG }

/**
 * A look of the bedside screen. [night] looks are dim single-colour on black (safe next to a bed, lowest brightness); desk looks are
 * brighter and coloured (a phone left standing on a desk). Colours are ARGB ints; [bright] is the screen brightness 0..1.
 */
data class BedsideLook(
    val id: String, val he: String, val en: String, val night: Boolean, val layout: BedsideLayout,
    val top: Int, val bottom: Int, val ink: Int, val accent: Int, val bright: Float,
)

object BedsideLooks {
    val ALL: List<BedsideLook> = listOf(
        BedsideLook("night_white", "לילה: לבן עמום", "Night: dim white", true, BedsideLayout.BIG, 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF8A8A8A.toInt(), 0xFF6B6B6B.toInt(), 0.03f),
        BedsideLook("night_amber", "לילה: ענבר חם", "Night: warm amber", true, BedsideLayout.BIG, 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFFB8741A.toInt(), 0xFF8A5512.toInt(), 0.03f),
        BedsideLook("night_red", "לילה: אדום עמוק", "Night: deep red", true, BedsideLayout.BIG, 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF9A1F1F.toInt(), 0xFF701717.toInt(), 0.02f),
        BedsideLook("night_blue", "לילה: כחול שקט", "Night: calm blue", true, BedsideLayout.BIG, 0xFF03050A.toInt(), 0xFF05070D.toInt(), 0xFF4F73A6.toInt(), 0xFF3A5880.toInt(), 0.03f),
        BedsideLook("night_analog", "לילה: שעון מחוגים", "Night: analog dial", true, BedsideLayout.ANALOG, 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF9A9A9A.toInt(), 0xFFB8741A.toInt(), 0.03f),
        BedsideLook("desk_sunrise", "שולחן: זריחה", "Desk: sunrise", false, BedsideLayout.BIG, 0xFF3A1C5A.toInt(), 0xFFB5481F.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFD27A.toInt(), 0.6f),
        BedsideLook("desk_ocean", "שולחן: אוקיינוס", "Desk: ocean", false, BedsideLayout.SPLIT, 0xFF0B2A4A.toInt(), 0xFF1F6AA0.toInt(), 0xFFFFFFFF.toInt(), 0xFF9AD7FF.toInt(), 0.6f),
        BedsideLook("desk_forest", "שולחן: יער", "Desk: forest", false, BedsideLayout.BIG, 0xFF0F2B20.toInt(), 0xFF2A6B45.toInt(), 0xFFF2FFF6.toInt(), 0xFFB8F0C8.toInt(), 0.6f),
        BedsideLook("desk_cards", "שולחן: כרטיסים", "Desk: flip cards", false, BedsideLayout.CARDS, 0xFF14181F.toInt(), 0xFF2A3342.toInt(), 0xFFF4F1EA.toInt(), 0xFFFFC857.toInt(), 0.6f),
        BedsideLook("desk_analog", "שולחן: שעון מחוגים בהיר", "Desk: bright analog", false, BedsideLayout.ANALOG, 0xFFF4EBD8.toInt(), 0xFFFFD9A8.toInt(), 0xFF22304A.toInt(), 0xFFC2410C.toInt(), 0.7f),
        BedsideLook("desk_paper", "שולחן: נייר בהיר", "Desk: light paper", false, BedsideLayout.SPLIT, 0xFFF7F3EA.toInt(), 0xFFEDE6D6.toInt(), 0xFF1F2933.toInt(), 0xFFC2410C.toInt(), 0.7f),
    )
    /** Biggest font size (sp) so that [chars] digit-wide glyphs fit in [availableDp] (a digit is about 0.58 em wide), never above [maxSp]. */
    fun fitSp(availableDp: Float, chars: Float, maxSp: Float): Float = minOf(maxSp, availableDp / (chars * 0.58f)).coerceAtLeast(24f)
    /** Narrow screens (phone upright) stack the time above the lines instead of putting them side by side. */
    fun narrow(widthDp: Float): Boolean = widthDp < 600f
    const val DEFAULT = "night_white"
    const val DESK_DEFAULT = "desk_sunrise"
    /** A night look id (anything else becomes the default night look). */
    fun validNight(id: String): String = ALL.firstOrNull { it.id == id && it.night }?.id ?: DEFAULT
    /** A desk look id (anything else becomes the default desk look). */
    fun validDesk(id: String): String = ALL.firstOrNull { it.id == id && !it.night }?.id ?: DESK_DEFAULT
    /** The look of a mode: night mode uses [night], desk mode uses [desk]. */
    fun forMode(nightMode: Boolean, night: String, desk: String): BedsideLook = byId(if (nightMode) validNight(night) else validDesk(desk))
    fun byId(id: String): BedsideLook = ALL.firstOrNull { it.id == id } ?: ALL.first()
    fun valid(id: String): String = byId(id).id
}

/** The lines the bedside screen can show; each one is a switch in settings. */
enum class BedsideItem(val id: String, val he: String, val en: String) {
    TEMP("temp", "טמפרטורה עכשיו ומצב השמיים", "Current temperature and sky"),
    HILO("hilo", "מקסימום ומינימום להיום", "Today's high and low"),
    DATE("date", "תאריך לועזי", "Gregorian date"),
    HEBREW("hebrew", "תאריך עברי", "Hebrew date"),
    ALARM("alarm", "השעון המעורר הבא", "Next alarm"),
    SUN("sun", "זריחה ושקיעה", "Sunrise and sunset");

    companion object { fun parse(csv: String): Set<BedsideItem> = csv.split(',').mapNotNull { id -> values().firstOrNull { it.id == id.trim() } }.toSet() }
}

/** Which small buttons the widget shows to open the night clock and / or the desk clock. */
object BedsideButtons {
    const val NONE = "none"; const val NIGHT = "night"; const val DESK = "desk"; const val BOTH = "both"
    val ALL = listOf(NONE, NIGHT, DESK, BOTH)
    fun valid(v: String): String = if (v in ALL) v else NIGHT
    fun night(v: String): Boolean = valid(v).let { it == NIGHT || it == BOTH }
    fun desk(v: String): Boolean = valid(v).let { it == DESK || it == BOTH }
    fun count(v: String): Int = (if (night(v)) 1 else 0) + (if (desk(v)) 1 else 0)
}
