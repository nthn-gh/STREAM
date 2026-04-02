package com.tech.stream.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PatientProfile(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    val name: String = "",
    val email: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null,   // ✅ add this
    val age: Int? = null,
    @SerialName("stroke_type") val strokeType: String? = null,
    val condition: String? = null,
    val status: String = "active",
    @SerialName("adherence_rate") val adherenceRate: Int = 0,
    @SerialName("total_sessions") val totalSessions: Int = 0,
    @SerialName("avg_accuracy") val avgAccuracy: Double = 0.0,
    @SerialName("current_streak") val currentStreak: Int = 0,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("last_session") val lastSession: String? = null,
    @SerialName("enrolled_date") val enrolledDate: String = ""

)

@Serializable
data class ProgressMetric(
    val id: String = "",
    @SerialName("patient_id") val patientId: String = "",
    val date: String = "",
    @SerialName("rom_degrees") val romDegrees: Int = 0,
    @SerialName("strength_score") val strengthScore: Int = 0,
    @SerialName("balance_score") val balanceScore: Int = 0,
    @SerialName("adherence_percent") val adherencePercent: Int = 0
)

@Serializable
data class PlanExercise(
    val id: String = "",
    @SerialName("plan_id") val planId: String = "",
    @SerialName("exercise_id") val exerciseId: String = "",
    val sets: Int = 3,
    val reps: Int = 10,
    @SerialName("duration_minutes") val durationMinutes: Int = 10,
    val difficulty: String = "medium",
    @SerialName("special_instructions") val specialInstructions: String? = null,
    val order: Int = 0,
    // Joined from exercises table
    val name: String = "",
    val description: String? = null,
    val category: String = ""
)

@Serializable
data class ExercisePlan(
    val id: String = "",
    @SerialName("patient_id") val patientId: String = "",
    @SerialName("therapist_id") val therapistId: String = "",
    val name: String = "",
    @SerialName("start_date") val startDate: String = "",
    @SerialName("end_date") val endDate: String = "",
    val status: String = "active",
    @SerialName("created_at") val createdAt: String? = null,   // ✅ add this
    @SerialName("updated_at") val updatedAt: String? = null    // ✅ add this
)