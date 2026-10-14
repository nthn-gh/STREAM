package com.tech.stream.ui.screens.patient

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.tech.stream.R
import com.tech.stream.data.model.AssignedExercise
import com.tech.stream.data.model.AssignedExerciseSide
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlin.math.ceil

// How an assigned exercise is described to the patient, in one place (Home, Exercises, Detail used to
// each have their own copy). Everything comes from the exercise; the words come from strings.xml.

/** "3 sets • 10 reps • 5 min" */
@Composable
fun exerciseLoadSummary(exercise: AssignedExercise): String = listOf(
    pluralStringResource(R.plurals.plural_sets, exercise.sets, exercise.sets),
    pluralStringResource(R.plurals.plural_reps, exercise.reps, exercise.reps),
    exerciseDurationText(exercise.durationSeconds)
).joinToString(" • ")

/** "Self-paced", "45 sec", "5 min" (rounded up to whole minutes). */
@Composable
fun exerciseDurationText(durationSeconds: Int): String = when {
    durationSeconds <= 0 -> stringResource(R.string.duration_self_paced)
    durationSeconds < 60 -> stringResource(R.string.duration_seconds, durationSeconds)
    else -> stringResource(R.string.duration_minutes, ceil(durationSeconds / 60.0).toInt())
}

/** The same duration for a stat card: just the number, or a dash when there is no set time. */
@Composable
fun exerciseDurationStatValue(durationSeconds: Int): String = when {
    durationSeconds <= 0 -> "—"
    else -> exerciseDurationText(durationSeconds)
}

/** "How far to move: 30°–90°" / "at least 30°" / "up to 90°", or null when the therapist set nothing. */
@Composable
fun exerciseRomText(minDegrees: Double?, maxDegrees: Double?): String? = when {
    minDegrees == null && maxDegrees == null -> null
    minDegrees != null && maxDegrees != null ->
        stringResource(R.string.exercise_rom_range, formatDegrees(minDegrees), formatDegrees(maxDegrees))
    minDegrees != null -> stringResource(R.string.exercise_rom_at_least, formatDegrees(minDegrees))
    else -> stringResource(R.string.exercise_rom_up_to, formatDegrees(maxDegrees ?: 0.0))
}

/** The degrees on their own ("30°–90°"), for a card that already has the title "How far to move". */
@Composable
fun exerciseRomValue(minDegrees: Double?, maxDegrees: Double?): String? = when {
    minDegrees == null && maxDegrees == null -> null
    minDegrees != null && maxDegrees != null -> "${formatDegrees(minDegrees)}–${formatDegrees(maxDegrees)}"
    minDegrees != null -> "${formatDegrees(minDegrees)}+"
    else -> "≤ ${formatDegrees(maxDegrees ?: 0.0)}"
}

fun formatDegrees(value: Double): String =
    if (value % 1.0 == 0.0) "${value.toInt()}°" else "${String.format(Locale.getDefault(), "%.1f", value)}°"

@Composable
fun sideLabel(side: AssignedExerciseSide?, lowercase: Boolean = false): String? = when (side) {
    AssignedExerciseSide.LEFT -> stringResource(if (lowercase) R.string.side_left_arm_lower else R.string.side_left_arm)
    AssignedExerciseSide.RIGHT -> stringResource(if (lowercase) R.string.side_right_arm_lower else R.string.side_right_arm)
    null -> null
}

/** "Today", "Yesterday", otherwise the date in the phone's format ("Oct 10, 2026" / "10 Okt 2026"); null if there is no usable date. */
@Composable
fun dayText(createdAt: String?, zone: ZoneId = ZoneId.systemDefault()): String? {
    val date = parseDateTime(createdAt, zone)?.toLocalDate() ?: parseDate(createdAt) ?: return null
    val today = LocalDate.now(zone)
    return when (date) {
        today -> stringResource(R.string.date_today)
        today.minusDays(1) -> stringResource(R.string.date_yesterday)
        else -> DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault()).format(date)
    }
}

/** The day, or "Recent session" when the session has no usable date. */
@Composable
fun sessionDayText(createdAt: String?): String = dayText(createdAt) ?: stringResource(R.string.date_recent_session)

/**
 * A message or notification time for people: "Today, 8:15 AM", "Oct 10, 2026, 8:15 AM" (the phone's
 * language, time zone and 12/24-hour setting). Never the raw "2026-10-10T08:17:05.456+00:00": returns
 * the day alone if there is no time, and null if there is no usable date.
 */
@Composable
fun timestampText(createdAt: String?, zone: ZoneId = ZoneId.systemDefault()): String? {
    val day = dayText(createdAt, zone) ?: return null
    val time = parseDateTime(createdAt, zone)?.let {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(Locale.getDefault()).format(it)
    }
    return if (time == null) day else "$day, $time"
}

/** An ISO timestamp with an offset, in [zone]; null for a plain date or anything else. */
internal fun parseDateTime(createdAt: String?, zone: ZoneId = ZoneId.systemDefault()): ZonedDateTime? {
    if (createdAt.isNullOrBlank()) return null
    return runCatching { OffsetDateTime.parse(createdAt).atZoneSameInstant(zone) }.getOrNull()
}

internal fun parseDate(createdAt: String?): LocalDate? {
    if (createdAt.isNullOrBlank()) return null
    return runCatching { OffsetDateTime.parse(createdAt).atZoneSameInstant(ZoneId.systemDefault()).toLocalDate() }
        .recoverCatching { LocalDate.parse(createdAt.take(10)) }
        .getOrNull()
}
