package com.clockweather.core.widget

/** Optional two-colour gradient behind the whole widget (drawn at the owner's background opacity, corner to corner). */
data class BackgroundGradient(val id: String, val he: String, val en: String, val from: Int, val to: Int)

object BackgroundGradients {
    const val NONE = "none"

    val ALL = listOf(
        BackgroundGradient("aurora", "זוהר צפוני", "Aurora", 0xFF0B3B3C.toInt(), 0xFF2B1B5A.toInt()),
        BackgroundGradient("dusk", "דמדומים", "Dusk", 0xFF2B1055.toInt(), 0xFFD7567A.toInt()),
        BackgroundGradient("ocean", "אוקיינוס", "Ocean", 0xFF0F4C75.toInt(), 0xFF3DB7D6.toInt()),
        BackgroundGradient("ember", "גחלים", "Ember", 0xFF3B0A0A.toInt(), 0xFFE4572E.toInt()),
        BackgroundGradient("forest", "יער", "Forest", 0xFF0B3D2E.toInt(), 0xFF4E9F3D.toInt()),
        BackgroundGradient("candy", "סוכריה", "Candy", 0xFFC471ED.toInt(), 0xFFF64F59.toInt()),
        BackgroundGradient("mono", "אפור", "Mono", 0xFF1B1B1F.toInt(), 0xFF4A4A55.toInt()),
        BackgroundGradient("gold", "זהב", "Gold", 0xFF3A2A05.toInt(), 0xFFD4A017.toInt()),
        BackgroundGradient("sky", "שמיים", "Sky", 0xFF1E5AA8.toInt(), 0xFF8EC5FC.toInt()),
        BackgroundGradient("rose", "ורד", "Rose", 0xFF5E1A3B.toInt(), 0xFFF08BA8.toInt()),
        BackgroundGradient("lagoon", "לגונה", "Lagoon", 0xFF004D5A.toInt(), 0xFF7AE7C7.toInt()),
        BackgroundGradient("royal", "מלכותי", "Royal", 0xFF1A1052.toInt(), 0xFF6A3FD4.toInt()),
    )

    fun byId(id: String): BackgroundGradient? = ALL.firstOrNull { it.id == id }
}
