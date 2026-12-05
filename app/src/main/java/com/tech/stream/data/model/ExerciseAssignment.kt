package com.tech.stream.data.model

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
    val demoUrl: String? = null,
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
