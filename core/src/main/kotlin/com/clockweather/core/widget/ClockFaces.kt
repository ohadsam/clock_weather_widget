package com.clockweather.core.widget

/** Dial of the analog clock. Procedural (drawn, no art files); every id is a valid [WidgetSettings.analogFace]. */
enum class AnalogFace(val id: String, val he: String, val en: String) {
    CLASSIC("classic", "קלאסי", "Classic"),
    MINIMAL("minimal", "מינימלי (4 סימנים)", "Minimal (4 ticks)"),
    NUMBERS("numbers", "ספרות", "Numbers"),
    ROMAN("roman", "ספרות רומיות", "Roman numerals"),
    DOTS("dots", "נקודות", "Dots"),
    MODERN("modern", "מודרני (ללא סימנים)", "Modern (no ticks)"),
    BAR("bar", "פסים עבים", "Bold bars");

    companion object { fun byId(id: String): AnalogFace = values().firstOrNull { it.id == id } ?: CLASSIC }
}

/** Painted dial background (art files `dial_<id>`); [dark] tells the code to draw light marks and hands on it. */
enum class DialArt(val id: String, val he: String, val en: String, val dark: Boolean) {
    NONE("none", "ללא (שקוף)", "None (transparent)", false),
    WOOD("wood", "עץ אגוז", "Walnut wood", true),
    MARBLE("marble", "שיש", "Marble", false),
    ENAMEL("enamel", "אמייל שנהב", "Ivory enamel", false),
    CARBON("carbon", "סיבי פחמן", "Carbon fibre", true),
    SUNBURST("sunburst", "מתכת שמש", "Sunburst metal", false),
    GUILLOCHE("guilloche", "גילושה זהב", "Gold guilloche", false);

    companion object { fun byId(id: String): DialArt = values().firstOrNull { it.id == id } ?: NONE }
}

/** Hands of the analog clock. */
enum class AnalogHands(val id: String, val he: String, val en: String) {
    ROUND("round", "עגולות", "Round"),
    SWORD("sword", "חרב", "Sword"),
    SLIM("slim", "דקות", "Slim"),
    BOLD("bold", "עבות", "Bold");

    companion object { fun byId(id: String): AnalogHands = values().firstOrNull { it.id == id } ?: ROUND }
}

/** Layout of the digital clock. */
enum class DigitalStyle(val id: String, val he: String, val en: String) {
    THIN("thin", "דק", "Thin"),
    BOLD("bold", "עבה", "Bold"),
    MONO("mono", "מונו", "Mono"),
    STACKED("stacked", "שעות מעל דקות", "Hours over minutes"),
    PILL("pill", "בכמוסה", "In a pill");

    companion object { fun byId(id: String): DigitalStyle = values().firstOrNull { it.id == id } ?: THIN }
}

/** Roman numeral text for a dial position 1..12. */
object DialNumerals {
    private val ROMAN = listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII")
    fun roman(n: Int): String = ROMAN[(n.coerceIn(1, 12)) - 1]
}
