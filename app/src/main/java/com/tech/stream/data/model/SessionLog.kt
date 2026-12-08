package com.tech.stream.data.model

import com.tech.stream.data.serialization.IntOrZeroSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SessionLog(
    val id: String = "",
    @SerialName("session_id") val sessionId: String = "",
    @SerialName("exercise_id") val exerciseId: String = "",
    @Serializable(with = IntOrZeroSerializer::class)
    @SerialName("reps_completed") val repsCompleted: Int = 0,
    // nullable: the column is nullable, and a null must not make a whole list fail to load
    @SerialName("accuracy_score") val accuracyScore: Double? = null,
    @SerialName("range_of_motion") val rangeOfMotion: Double? = null,
    @SerialName("validation_status") val validationStatus: String? = null,
    @SerialName("validation_reason") val validationReason: String? = null,
    val notes: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)
