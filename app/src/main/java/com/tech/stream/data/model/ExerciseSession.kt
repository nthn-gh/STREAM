package com.tech.stream.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ExerciseSession(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("exercise_name") val exerciseName: String = "",
    @SerialName("reps_completed") val repsCompleted: Int = 0,
    @SerialName("target_reps") val targetReps: Int = 10,
    @SerialName("duration_seconds") val durationSeconds: Int = 0,
    @SerialName("completion_percent") val completionPercent: Double = 0.0,
    val score: String = "",
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class ExerciseSessionInsert(
    @SerialName("user_id") val userId: String,
    @SerialName("exercise_name") val exerciseName: String,
    @SerialName("reps_completed") val repsCompleted: Int,
    @SerialName("target_reps") val targetReps: Int,
    @SerialName("duration_seconds") val durationSeconds: Int,
    @SerialName("completion_percent") val completionPercent: Double,
    val score: String
)