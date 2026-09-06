package com.tech.stream.data.model

import com.tech.stream.data.serialization.IntOrZeroSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PlanExerciseDetail(
    val id: String = "",
    @SerialName("plan_id") val planId: String = "",
    @SerialName("exercise_id") val exerciseId: String = "",
    @Serializable(with = IntOrZeroSerializer::class)
    val sets: Int = 0,
    @Serializable(with = IntOrZeroSerializer::class)
    val reps: Int = 0,
    @Serializable(with = IntOrZeroSerializer::class)
    @SerialName("duration_seconds") val durationSeconds: Int = 0,
    @SerialName("rom_min_degrees") val romMinDegrees: Double? = null,
    @SerialName("rom_max_degrees") val romMaxDegrees: Double? = null,
    val difficulty: String? = null,
    @SerialName("special_instructions") val specialInstructions: String? = null,
    @Serializable(with = IntOrZeroSerializer::class)
    @SerialName("order") val orderIndex: Int = 0,
    val exercise: Exercise? = null
)

data class AssignedExercise(
    val planId: String,
    val planExerciseId: String,
    val exerciseId: String,
    val exerciseName: String,
    val description: String? = null,
    val instructions: String? = null,
    val category: String,
    val difficulty: String,
    val thumbnailUrl: String? = null,
    val targetJoints: List<String> = emptyList(),
    val videoUrl: String? = null,
    val sets: Int,
    val reps: Int,
    val durationSeconds: Int,
    val romMinDegrees: Double? = null,
    val romMaxDegrees: Double? = null,
    val specialInstructions: String? = null,
    val orderIndex: Int = 0
) {
    val durationMinutes: Int
        get() = if (durationSeconds <= 0) 0 else kotlin.math.ceil(durationSeconds / 60.0).toInt()
}
