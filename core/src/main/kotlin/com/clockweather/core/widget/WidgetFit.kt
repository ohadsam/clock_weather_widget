package com.clockweather.core.widget

/** What a widget of a given size cannot show, and the smallest size (or the next kind) that would show all of it. */
data class FitReport(
    val dropped: List<Section>,
    /** Height in dp at which everything asked for fits (the current height when nothing is dropped). */
    val needHeightDp: Int,
    /** Same in launcher cells (rounded up). */
    val needCellsHigh: Int,
    /** True when the width, not the height, is what blocks a section (the weather panel and world clocks need a minimum width). */
    val widthBlocks: Boolean,
    /** A bigger kind worth switching to when this one is a small tile and sections are dropped; null otherwise. */
    val upgradeTo: WidgetKind?,
    /** Smallest height (dp) that still shows everything asked for. */
    val minHeightDp: Int = needHeightDp,
    /** Launcher cells of height the widget has beyond what its content needs (>= 2 means "this could be smaller"). */
    val spareCells: Int = 0,
) {
    val fits get() = dropped.isEmpty()
    val roomy get() = fits && spareCells >= 2
}

/**
 * Compares what the owner asked a widget to show with what [WidgetLayout.plan] managed to place. Pure and tested; the settings
 * screen uses it to suggest "make it taller" or "use the bigger widget type" instead of silently hiding rows.
 */
object WidgetFit {
    private const val CELL_DP = 73
    private const val CELL_GAP_DP = 16

    fun cellsFor(dp: Int): Int = ((dp + CELL_GAP_DP + CELL_DP - 1) / CELL_DP).coerceAtLeast(1)

    fun analyze(widthDp: Int, heightDp: Int, settings: WidgetSettings, kind: WidgetKind): FitReport {
        if (kind == WidgetKind.STRIP) return FitReport(emptyList(), heightDp, cellsFor(heightDp), false, null)
        val shaped = kind.shape(settings)
        val wanted = WidgetLayout.wantedSections(shaped, widthDp)
        val plan = WidgetLayout.plan(widthDp, heightDp, settings, kind)
        val dropped = wanted.filter { it !in plan }
        if (dropped.isEmpty()) {
            var min = 40
            while (min < heightDp && wanted.any { it !in WidgetLayout.plan(widthDp, min, settings, kind) }) min += 4
            return FitReport(emptyList(), heightDp, cellsFor(heightDp), false, null, min, (cellsFor(heightDp) - cellsFor(min)).coerceAtLeast(0))
        }
        val widthBlocks = dropped.any { (it == Section.WEATHER_PANEL && widthDp < WidgetLayout.MIN_WIDTH_FOR_PANEL) || (it == Section.WORLD_CLOCKS && widthDp < WidgetLayout.MIN_WIDTH_FOR_WORLD) }
        var need = heightDp
        while (need < 900 && wanted.any { it !in WidgetLayout.plan(widthDp, need, settings, kind) && !blockedByWidth(it, widthDp) }) need += 4
        return FitReport(dropped, need, cellsFor(need), widthBlocks, kind.upgrade(), need, 0)
    }

    private fun blockedByWidth(s: Section, w: Int) = (s == Section.WEATHER_PANEL && w < WidgetLayout.MIN_WIDTH_FOR_PANEL) || (s == Section.WORLD_CLOCKS && w < WidgetLayout.MIN_WIDTH_FOR_WORLD)
}
