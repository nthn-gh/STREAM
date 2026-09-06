package com.tech.stream.data.model

import com.tech.stream.data.serialization.IntOrZeroSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PlanExercise(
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
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

typealias PlanExerciseRow = PlanExercise
