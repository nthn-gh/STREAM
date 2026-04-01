package com.tech.stream.data.supabase

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ExerciseSession(
    val id: String? = null,

    @SerialName("user_id")
    val userId: String,

    @SerialName("exercise_name")
    val exerciseName: String,

    @SerialName("reps_completed")
    val repsCompleted: Int,

    @SerialName("target_reps")
    val targetReps: Int = 10,

    @SerialName("duration_seconds")
    val durationSeconds: Int,

    @SerialName("completion_percent")
    val completionPercent: Double,

    val score: String,           // "Excellent" | "Good" | "Fair" | "Keep Trying"

    @SerialName("created_at")
    val createdAt: String? = null
)