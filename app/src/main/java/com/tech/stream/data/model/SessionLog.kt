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
    @SerialName("accuracy_score") val accuracyScore: Double = 0.0,
    @SerialName("range_of_motion") val rangeOfMotion: Double? = null,
    val notes: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)
