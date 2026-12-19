package com.clockweather.core.widget

/** Ready-made looks for the Settings gallery: one tap sets style, colours, plates and text colour; everything else the owner chose stays. Pure. */
object Themes {
    data class Theme(val id: String, val he: String, val en: String, val apply: (WidgetSettings) -> WidgetSettings)

    val ALL: List<Theme> = listOf(
        Theme("clear_day", "יום צלול", "Clear day") { it.copy(clockStyle = ClockStyle.FLIP, paletteId = "classic_white", backgroundAlphaPct = 0, panelAlphaPct = 75, textColor = "auto", textPlatePct = 0, goldenClock = false) },
        Theme("gold_night", "לילה בזהב", "Gold night") { it.copy(clockStyle = ClockStyle.POCKET, pocketMetal = "gold", paletteId = "midnight", backgroundAlphaPct = 35, panelAlphaPct = 70, textColor = "gold", textPlatePct = 0, goldenClock = false) },
        Theme("ocean_glass", "זכוכית אוקיינוס", "Ocean glass") { it.copy(clockStyle = ClockStyle.DIGITAL, paletteId = "ocean", backgroundAlphaPct = 0, panelAlphaPct = 55, textColor = "auto", textPlatePct = 30, goldenClock = true) },
        Theme("sand_quiet", "חול שקט", "Quiet sand") { it.copy(clockStyle = ClockStyle.MINIMAL, paletteId = "sand", backgroundAlphaPct = 0, panelAlphaPct = 60, textColor = "dark", textPlatePct = 0, goldenClock = false) },
        Theme("forest_classic", "יער קלאסי", "Classic forest") { it.copy(clockStyle = ClockStyle.ANALOG, paletteId = "forest", backgroundAlphaPct = 0, panelAlphaPct = 70, textColor = "auto", textPlatePct = 0, goldenClock = false) },
        Theme("graphite_pro", "גרפיט מקצועי", "Graphite pro") { it.copy(clockStyle = ClockStyle.DIGITAL, paletteId = "graphite", backgroundAlphaPct = 20, panelAlphaPct = 80, textColor = "light", textPlatePct = 25, goldenClock = true) },
        Theme("sunset_glow", "זוהר שקיעה", "Sunset glow") { it.copy(clockStyle = ClockStyle.FLIP, paletteId = "sunset", backgroundAlphaPct = 0, panelAlphaPct = 65, textColor = "auto", textPlatePct = 20, goldenClock = false) },
    )

    fun byId(id: String): Theme? = ALL.firstOrNull { it.id == id }
}
