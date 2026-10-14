package com.tech.stream.ui.screens.patient

/**
 * Whether any patient statistic (sessions, movement score, days in a row) is shown on a screen.
 *
 * **Off.** The four columns on `patients` hold leftover test values (3 of 10 patients show sessions although
 * none was ever completed), the database only recomputes them when a session is completed, the streak and
 * "plan followed" never decay, and "plan followed" has no defined denominator (plans store no frequency).
 * See docs/patient-stats-plan.md. Until the `patient_stats` view exists and both apps read it, no screen
 * shows these numbers. Turning this on shows them from the nullable model: a real 0 is "0", anything not
 * known is a dash ([statText]), never an invented 0.
 */
internal object PatientStatsGate {
    val shown: Boolean = false
}

/** What the Home stat row and the streak pill show. null (the whole object) = hidden. A null field = not known. */
internal class HomeStats(val sessions: String?, val streak: String?)

/** What the Profile stat row shows. null (the whole object) = hidden. A null field = not known. */
internal class ProfileStats(val sessions: Int?, val movementScore: Double?)

internal const val STAT_UNKNOWN = "—"

/** A count, or a dash when it is not known. A real 0 is "0". */
internal fun statText(value: Int?): String = value?.toString() ?: STAT_UNKNOWN

/** A whole percent, or a dash when it is not known. A real 0 is "0%". */
internal fun statPercentText(value: Double?): String = value?.let { "${it.toInt()}%" } ?: STAT_UNKNOWN
