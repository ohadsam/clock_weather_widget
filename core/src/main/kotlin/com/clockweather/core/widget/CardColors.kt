package com.clockweather.core.widget

/** A colour for the flip cards themselves (top half to bottom half), chosen independently of the palette; the digit colour is derived so it is always readable. */
data class CardColor(val id: String, val he: String, val en: String, val top: Int, val bottom: Int) {
    val digit: Int get() = CardColors.digitFor(top, bottom)
}

object CardColors {
    const val AUTO = "auto"

    val ALL = listOf(
        CardColor("white", "לבן", "White", 0xFFFFFFFF.toInt(), 0xFFE9E9EC.toInt()),
        CardColor("graphite", "גרפיט", "Graphite", 0xFF3A3D42.toInt(), 0xFF24272B.toInt()),
        CardColor("black", "שחור", "Black", 0xFF1E1E22.toInt(), 0xFF0C0C0E.toInt()),
        CardColor("red", "אדום", "Red", 0xFFD32F2F.toInt(), 0xFFA31515.toInt()),
        CardColor("orange", "כתום", "Orange", 0xFFFB8C00.toInt(), 0xFFE65100.toInt()),
        CardColor("yellow", "צהוב", "Yellow", 0xFFFFE066.toInt(), 0xFFFFC400.toInt()),
        CardColor("green", "ירוק", "Green", 0xFF2E7D32.toInt(), 0xFF1B5E20.toInt()),
        CardColor("teal", "טורקיז", "Teal", 0xFF00897B.toInt(), 0xFF00574B.toInt()),
        CardColor("blue", "כחול", "Blue", 0xFF1E88E5.toInt(), 0xFF1259A8.toInt()),
        CardColor("navy", "כחול כהה", "Navy", 0xFF1F3A8A.toInt(), 0xFF16296B.toInt()),
        CardColor("purple", "סגול", "Purple", 0xFF7B1FA2.toInt(), 0xFF4A148C.toInt()),
        CardColor("pink", "ורוד", "Pink", 0xFFF48FB1.toInt(), 0xFFEC5F94.toInt()),
        CardColor("gold", "זהב", "Gold", 0xFFF5D76E.toInt(), 0xFFC9A227.toInt()),
        CardColor("sunset", "שקיעה", "Sunset", 0xFFFFB347.toInt(), 0xFFE0457B.toInt()),
        CardColor("ocean", "אוקיינוס", "Ocean", 0xFF4FC3F7.toInt(), 0xFF1565C0.toInt()),
        CardColor("aurora", "זוהר צפוני", "Aurora", 0xFF1A8FA8.toInt(), 0xFF3B3FC0.toInt()),
        CardColor("berry", "פירות יער", "Berry", 0xFFE91E63.toInt(), 0xFF6A1B9A.toInt()),
        CardColor("forest", "יער", "Forest", 0xFF43A047.toInt(), 0xFF1B5E20.toInt()),
    )

    fun byId(id: String): CardColor? = ALL.firstOrNull { it.id == id }

    /** Near-black on light cards, white on dark ones, whichever reads better on the average of both halves. */
    fun digitFor(top: Int, bottom: Int): Int {
        val dark = 0xFF111111.toInt(); val light = 0xFFFFFFFF.toInt()
        val worstDark = minOf(Palettes.contrast(dark, top), Palettes.contrast(dark, bottom))
        val worstLight = minOf(Palettes.contrast(light, top), Palettes.contrast(light, bottom))
        return if (worstDark >= worstLight) dark else light
    }
}
