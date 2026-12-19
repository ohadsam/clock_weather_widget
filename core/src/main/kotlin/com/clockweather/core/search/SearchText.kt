package com.clockweather.core.search

/** Pure matching for the app's global search: case-, niqqud- and punctuation-insensitive, every word of the query must appear. */
object SearchText {
    private val NIQQUD = Regex("[\\u0591-\\u05C7]")
    private val PUNCT = Regex("[\"'׳״`´’“”.,;:!?()\\[\\]{}\\-–—_/\\\\]")

    fun normalize(s: String): String = s.lowercase().replace(NIQQUD, "").replace(PUNCT, " ").replace(Regex("\\s+"), " ").trim()

    fun tokens(query: String): List<String> = normalize(query).split(' ').filter { it.isNotEmpty() }

    /** 0 = no match; higher = better (all words found; title start and whole-word hits rank higher). */
    fun score(query: String, title: String, extra: String = ""): Int {
        val q = tokens(query)
        if (q.isEmpty()) return 0
        val t = normalize(title)
        val all = t + " " + normalize(extra)
        if (!q.all { all.contains(it) }) return 0
        var s = 10
        if (q.all { t.contains(it) }) s += 20
        if (t.startsWith(q.first())) s += 10
        val words = t.split(' ')
        s += q.count { w -> words.any { it == w } } * 3
        return s
    }
}
