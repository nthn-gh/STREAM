package com.tech.stream.data.model

/**
 * The four score bands a finished session falls into, by the share of its target reps completed.
 * This is the one place the thresholds and the band names live: the chips, the colour key, the bar
 * colours, the Help answer ("What do the scores mean?") and [SessionHistoryItem.score] all come from
 * here, and ScoreBandSingleSourceTest fails if any of them drifts.
 *
 * [englishName] is the stored/legacy name; what the patient reads comes from strings.xml
 * (score_excellent, score_good, score_fair, score_needs_work).
 */
enum class ScoreBand(val minPercent: Int, val englishName: String) {
    EXCELLENT(90, "Excellent"),
    GOOD(70, "Good"),
    FAIR(50, "Fair"),
    NEEDS_WORK(0, "Needs Work");

    companion object {
        /** The band for a completion percentage (entries are ordered best first). */
        fun forPercent(percent: Double): ScoreBand = entries.first { percent >= it.minPercent }
    }
}
