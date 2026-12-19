package com.clockweather.core.widget

/**
 * The typeface of the big numbers (clock digits and temperatures). [family] is an Android system family name, so no font file is bundled;
 * [bold] asks for the bold variant. [DEFAULT] keeps each clock style's own look (thin digital, light flip cards).
 */
enum class NumberFont(val id: String, val family: String?, val bold: Boolean, val he: String, val en: String) {
    DEFAULT("default", null, false, "ברירת מחדל", "Default"),
    THIN("thin", "sans-serif-thin", false, "דק", "Thin"),
    LIGHT("light", "sans-serif-light", false, "קל", "Light"),
    REGULAR("regular", "sans-serif", false, "רגיל", "Regular"),
    MEDIUM("medium", "sans-serif-medium", false, "בינוני", "Medium"),
    BLACK("black", "sans-serif-black", false, "עבה", "Black"),
    CONDENSED("condensed", "sans-serif-condensed", false, "צר", "Condensed"),
    SERIF("serif", "serif", false, "סריף", "Serif"),
    MONO("mono", "monospace", false, "מונו", "Mono"),
    CASUAL("casual", "casual", false, "קליל", "Casual"),
    CURSIVE("cursive", "cursive", false, "כתב", "Cursive");

    companion object { fun byId(id: String): NumberFont = values().firstOrNull { it.id == id } ?: DEFAULT }
}
