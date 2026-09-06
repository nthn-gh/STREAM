package com.tech.stream.data.model

import com.tech.stream.data.serialization.DoubleOrZeroSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PatientProfile(
    val id: String = "",
    @SerialName("user_id") val userId: String? = null,
    @SerialName("therapist_id") val therapistId: String? = null,
    val fullName: String = "",
    val email: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val age: Int? = null,
    @SerialName("stroke_type") val strokeType: String? = null,
    val condition: String? = null,
    @SerialName("enrolled_date") val enrolledDate: String? = null,
    val status: String = "active",
    @SerialName("last_session") val lastSession: String? = null,
    @SerialName("adherence_rate") val adherenceRate: Int = 0,
    @SerialName("total_sessions") val totalSessions: Int = 0,
    @SerialName("avg_accuracy") val avgAccuracy: Double = 0.0,
    @SerialName("current_streak") val currentStreak: Int = 0,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
) {
    val name: String
        get() = fullName
}

@Serializable
data class PatientAggregateUpdate(
    @SerialName("total_sessions") val totalSessions: Int,
    @SerialName("last_session") val lastSession: String?,
    @SerialName("avg_accuracy") val avgAccuracy: Double,
    @SerialName("adherence_rate") val adherenceRate: Int,
    @SerialName("current_streak") val currentStreak: Int
)

@Serializable
data class ProgressMetric(
    val id: String = "",
    @SerialName("patient_id") val patientId: String = "",
    val date: String = "",
    @Serializable(with = DoubleOrZeroSerializer::class)
    @SerialName("rom_degrees") val romDegrees: Double = 0.0,
    @Serializable(with = DoubleOrZeroSerializer::class)
    @SerialName("strength_score") val strengthScore: Double = 0.0,
    @Serializable(with = DoubleOrZeroSerializer::class)
    @SerialName("balance_score") val balanceScore: Double = 0.0,
    @Serializable(with = DoubleOrZeroSerializer::class)
    @SerialName("adherence_percent") val adherencePercent: Double = 0.0,
    @SerialName("created_at") val createdAt: String? = null
)
