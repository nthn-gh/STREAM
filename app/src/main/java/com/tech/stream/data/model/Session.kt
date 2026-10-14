package com.tech.stream.data.model

import com.tech.stream.data.serialization.IntOrZeroSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Session(
    val id: String = "",
    @SerialName("patient_id") val patientId: String = "",
    @SerialName("plan_id") val planId: String? = null,
    @SerialName("exercise_id") val exerciseId: String? = null,
    @SerialName("started_at") val startedAt: String? = null,
    @SerialName("completed_at") val completedAt: String? = null,
    // nullable: the column is nullable, and a null must not make a whole list fail to load
    val status: String? = null,
    @Serializable(with = IntOrZeroSerializer::class)
    @SerialName("duration_seconds") val durationSeconds: Int = 0,
    @SerialName("created_at") val createdAt: String? = null
)

data class SessionHistoryItem(
    val id: String = "",
    val patientId: String = "",
    val planId: String = "",
    val exerciseId: String = "",
    val exerciseName: String = "",
    val startedAt: String? = null,
    val completedAt: String? = null,
    val status: String = "",
    val repsCompleted: Int = 0,
    val targetReps: Int = 0,
    /** null = not known (no log, or the log has no score); shown as a dash, never as 0. */
    val accuracyScore: Double? = null,
    val rangeOfMotion: Double? = null,
    val notes: String? = null,
    val durationSeconds: Int = 0
) {
    val completionPercent: Double
        get() = if (targetReps > 0) {
            (repsCompleted.toDouble() / targetReps.toDouble()) * 100.0
        } else {
            accuracyScore ?: 0.0
        }.coerceIn(0.0, 100.0)

    val accuracyPercent: Double?
        get() = accuracyScore

    val feedbackSummary: String?
        get() = notes

    val formQuality: String?
        get() = notes

    val date: String
        get() = (completedAt ?: startedAt).orEmpty().take(10)

    val durationMinutes: Int
        get() = if (durationSeconds <= 0) 0 else kotlin.math.ceil(durationSeconds / 60.0).toInt()

    val setsCompleted: Int
        get() = if (repsCompleted > 0) 1 else 0

    val createdAt: String?
        get() = completedAt ?: startedAt

    val band: ScoreBand
        get() = ScoreBand.forPercent(completionPercent)

    /** The band's stored name; what the patient reads comes from strings.xml through [band]. */
    val score: String
        get() = band.englishName
}

typealias SessionWithExercise = SessionHistoryItem
