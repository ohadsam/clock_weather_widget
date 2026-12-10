package com.clockweather.core.widget

import kotlin.math.pow

/** Colour of one look, as ARGB ints (the widget bitmap and the Compose preview read the same table). */
data class Palette(
    val id: String,
    val he: String,
    val en: String,
    val cardTop: Int,
    val cardBottom: Int,
    val digit: Int,
    val panel: Int,
    val panelText: Int,
    val accent: Int,
    val hinge: Int,
)

object Palettes {
    val ALL = listOf(
        Palette("classic_white", "לבן קלאסי", "Classic white", 0xFFFFFFFF.toInt(), 0xFFE9E9EC.toInt(), 0xFF111111.toInt(), 0xFF1B1B1D.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFB300.toInt(), 0xFFB5B5BA.toInt()),
        Palette("graphite", "גרפיט", "Graphite", 0xFF3A3D42.toInt(), 0xFF2B2E33.toInt(), 0xFFF5F5F5.toInt(), 0xFF16181B.toInt(), 0xFFF5F5F5.toInt(), 0xFF4FC3F7.toInt(), 0xFF121316.toInt()),
        Palette("sand", "חול", "Sand", 0xFFF6EBD7.toInt(), 0xFFE8D8BB.toInt(), 0xFF3B2F1E.toInt(), 0xFF3B2F1E.toInt(), 0xFFFFF4E0.toInt(), 0xFFE07A1F.toInt(), 0xFFB9A57F.toInt()),
        Palette("ocean", "אוקיינוס", "Ocean", 0xFFDFF3FA.toInt(), 0xFFBFE3F2.toInt(), 0xFF0B2A3C.toInt(), 0xFF0B2A3C.toInt(), 0xFFEAF8FF.toInt(), 0xFF00B0FF.toInt(), 0xFF8DB8CB.toInt()),
        Palette("sunset", "שקיעה", "Sunset", 0xFFFFE3D1.toInt(), 0xFFFFC9A8.toInt(), 0xFF4A1D12.toInt(), 0xFF4A1D12.toInt(), 0xFFFFEFE6.toInt(), 0xFFFF6D3A.toInt(), 0xFFD59C80.toInt()),
        Palette("forest", "יער", "Forest", 0xFFE3EFE0.toInt(), 0xFFC9DEC4.toInt(), 0xFF14301C.toInt(), 0xFF14301C.toInt(), 0xFFEAF6E7.toInt(), 0xFF66BB6A.toInt(), 0xFF93AE8E.toInt()),
        Palette("midnight", "חצות", "Midnight", 0xFF1A2238.toInt(), 0xFF111829.toInt(), 0xFFF2F5FF.toInt(), 0xFF0B0F1C.toInt(), 0xFFF2F5FF.toInt(), 0xFF8C9EFF.toInt(), 0xFF080B14.toInt()),
        Palette("rose_gold", "רוז גולד", "Rose gold", 0xFFFFF1EC.toInt(), 0xFFF4CFC4.toInt(), 0xFF4A1F1A.toInt(), 0xFF4A1F1A.toInt(), 0xFFFFF1EC.toInt(), 0xFFE8A090.toInt(), 0xFFC9998C.toInt()),
        Palette("lavender", "לבנדר", "Lavender", 0xFFF1E9FF.toInt(), 0xFFD9C6FA.toInt(), 0xFF2B1850.toInt(), 0xFF2B1850.toInt(), 0xFFF4EEFF.toInt(), 0xFFB388FF.toInt(), 0xFFAA95D6.toInt()),
        Palette("mint", "מנטה", "Mint", 0xFFE4FBF1.toInt(), 0xFFBDEFD9.toInt(), 0xFF0E3B2B.toInt(), 0xFF0E3B2B.toInt(), 0xFFE8FFF5.toInt(), 0xFF1DE9B6.toInt(), 0xFF8CC9B2.toInt()),
        Palette("coral", "אלמוג", "Coral", 0xFFFFE1DA.toInt(), 0xFFFFB4A2.toInt(), 0xFF5A1A10.toInt(), 0xFF5A1A10.toInt(), 0xFFFFEDE8.toInt(), 0xFFFF5252.toInt(), 0xFFD98F80.toInt()),
        Palette("royal_blue", "כחול מלכותי", "Royal blue", 0xFF2C4BA8.toInt(), 0xFF1E3680.toInt(), 0xFFFFFFFF.toInt(), 0xFF0F1D4A.toInt(), 0xFFFFFFFF.toInt(), 0xFF82B1FF.toInt(), 0xFF142456.toInt()),
        Palette("crimson", "ארגמן", "Crimson", 0xFFA3202F.toInt(), 0xFF7A1520.toInt(), 0xFFFFFFFF.toInt(), 0xFF3D0A10.toInt(), 0xFFFFF0F0.toInt(), 0xFFFF8A80.toInt(), 0xFF4F0D15.toInt()),
        Palette("emerald", "אזמרגד", "Emerald", 0xFF1A7F52.toInt(), 0xFF136240.toInt(), 0xFFFFFFFF.toInt(), 0xFF0A2E1F.toInt(), 0xFFEAFFF4.toInt(), 0xFF69F0AE.toInt(), 0xFF0C3D29.toInt()),
        Palette("amber_glow", "ענבר", "Amber", 0xFFFFE08A.toInt(), 0xFFFFC24A.toInt(), 0xFF3D2600.toInt(), 0xFF3D2600.toInt(), 0xFFFFF3D0.toInt(), 0xFFFFB300.toInt(), 0xFFC9A04A.toInt()),
        Palette("aurora", "זוהר צפוני", "Aurora", 0xFF123C4A.toInt(), 0xFF0B2733.toInt(), 0xFFE8FFFB.toInt(), 0xFF071A22.toInt(), 0xFFE8FFFB.toInt(), 0xFF5EF2C8.toInt(), 0xFF051015.toInt()),
        Palette("neon", "ניאון", "Neon", 0xFF1A1033.toInt(), 0xFF0D0820.toInt(), 0xFFF5F0FF.toInt(), 0xFF07040F.toInt(), 0xFFF5F0FF.toInt(), 0xFF00F0FF.toInt(), 0xFF05030B.toInt()),
        Palette("candy", "סוכריה", "Candy", 0xFFFFD6EC.toInt(), 0xFFD6E6FF.toInt(), 0xFF3A1646.toInt(), 0xFF3A1646.toInt(), 0xFFFFF0FA.toInt(), 0xFFFF4FA3.toInt(), 0xFFB9A6CF.toInt()),
        Palette("steel", "פלדה", "Steel", 0xFFD9E2EC.toInt(), 0xFFB8C6D6.toInt(), 0xFF1B2735.toInt(), 0xFF1B2735.toInt(), 0xFFEEF3F8.toInt(), 0xFF4A90D9.toInt(), 0xFF8A9AAC.toInt()),
        Palette("chocolate", "שוקולד", "Chocolate", 0xFF5A3A2E.toInt(), 0xFF3F2820.toInt(), 0xFFFFEFE3.toInt(), 0xFF24140F.toInt(), 0xFFFFEFE3.toInt(), 0xFFE0A96D.toInt(), 0xFF2A1812.toInt()),
        Palette("sunrise", "זריחה", "Sunrise", 0xFFFFF0C2.toInt(), 0xFFFFC9A3.toInt(), 0xFF4B2208.toInt(), 0xFF4B2208.toInt(), 0xFFFFF4E0.toInt(), 0xFFFF7043.toInt(), 0xFFD9A876.toInt()),
        Palette("ice", "קרח", "Ice", 0xFFF0FAFF.toInt(), 0xFFD3EEFA.toInt(), 0xFF0B3550.toInt(), 0xFF0B3550.toInt(), 0xFFF0FAFF.toInt(), 0xFF29B6F6.toInt(), 0xFF9FC4D6.toInt()),
        Palette("plum", "שזיף", "Plum", 0xFF5B2A6B.toInt(), 0xFF401A4D.toInt(), 0xFFFFFFFF.toInt(), 0xFF220D2B.toInt(), 0xFFF9EEFF.toInt(), 0xFFE1A3F5.toInt(), 0xFF2D1136.toInt()),
    )
    /** Festive looks, used only by [Season]; they are not offered in the colour chips. */
    val SEASONAL = listOf(
        Palette("s_hanukkah", "חנוכה", "Hanukkah", 0xFF1F3A8A.toInt(), 0xFF16296B.toInt(), 0xFFFFFFFF.toInt(), 0xFF0E1A47.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFD54F.toInt(), 0xFF0A1233.toInt()),
        Palette("s_pesach", "פסח", "Passover", 0xFFFFFFFF.toInt(), 0xFFF1EBD2.toInt(), 0xFF2C3A1E.toInt(), 0xFF2C3A1E.toInt(), 0xFFFFFBEA.toInt(), 0xFFC9A227.toInt(), 0xFFCFC7A0.toInt()),
        Palette("s_rosh_hashana", "ראש השנה", "Rosh Hashana", 0xFFFFE9B8.toInt(), 0xFFFFD27A.toInt(), 0xFF5A1A12.toInt(), 0xFF5A1A12.toInt(), 0xFFFFF2DC.toInt(), 0xFFC62828.toInt(), 0xFFD9A94F.toInt()),
        Palette("s_sukkot", "סוכות", "Sukkot", 0xFFE6F2D5.toInt(), 0xFFC8DFA8.toInt(), 0xFF1E3A12.toInt(), 0xFF1E3A12.toInt(), 0xFFF1FAE6.toInt(), 0xFFF9A825.toInt(), 0xFF9DB57B.toInt()),
        Palette("s_purim", "פורים", "Purim", 0xFFF3E1FA.toInt(), 0xFFDDB8EE.toInt(), 0xFF3B0F52.toInt(), 0xFF3B0F52.toInt(), 0xFFFBEEFF.toInt(), 0xFFEC407A.toInt(), 0xFFB48CC7.toInt()),
        Palette("s_tu_bishvat", "ט״ו בשבט", "Tu BiShvat", 0xFFFFF1F6.toInt(), 0xFFFAD4E2.toInt(), 0xFF1F3B1A.toInt(), 0xFF1F3B1A.toInt(), 0xFFFFF5F8.toInt(), 0xFF7CB342.toInt(), 0xFFD9A6BA.toInt()),
        Palette("s_shavuot", "שבועות", "Shavuot", 0xFFFFFFFF.toInt(), 0xFFE8F3E4.toInt(), 0xFF1B3A24.toInt(), 0xFF1B3A24.toInt(), 0xFFF4FFF4.toInt(), 0xFFFFC107.toInt(), 0xFFB6CFB0.toInt()),
        Palette("s_independence", "יום העצמאות", "Independence Day", 0xFFFFFFFF.toInt(), 0xFFDCE9FB.toInt(), 0xFF0B2B6B.toInt(), 0xFF0B2B6B.toInt(), 0xFFFFFFFF.toInt(), 0xFF1E6BFF.toInt(), 0xFFA9BEE0.toInt()),
        Palette("s_lag_baomer", "ל״ג בעומר", "Lag BaOmer", 0xFF3B2412.toInt(), 0xFF2A190C.toInt(), 0xFFFFE0B2.toInt(), 0xFF1C1008.toInt(), 0xFFFFE0B2.toInt(), 0xFFFF6D00.toInt(), 0xFF140B05.toInt()),
    )
    val DEFAULT = ALL.first()
    fun byId(id: String): Palette? = ALL.firstOrNull { it.id == id } ?: SEASONAL.firstOrNull { it.id == id }

    private fun lin(c: Int): Double { val v = c / 255.0; return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4) }
    fun luminance(argb: Int): Double = 0.2126 * lin((argb shr 16) and 0xFF) + 0.7152 * lin((argb shr 8) and 0xFF) + 0.0722 * lin(argb and 0xFF)

    /** WCAG contrast ratio of two opaque colours. */
    fun contrast(a: Int, b: Int): Double {
        val la = luminance(a); val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }
}
