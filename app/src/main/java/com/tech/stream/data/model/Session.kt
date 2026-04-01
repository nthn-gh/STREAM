package com.tech.stream.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Session(
    val id: String? = null,

    @SerialName("patient_id")
    val patientId: String,              // references public.patients(id)

    @SerialName("exercise_id")
    val exerciseId: String,             // NOT NULL in DB

    val date: String,                   // date format "YYYY-MM-DD"

    @SerialName("sets_completed")
    val setsCompleted: Int = 0,

    @SerialName("reps_completed")
    val repsCompleted: Int = 0,

    @SerialName("accuracy_percent")
    val accuracyPercent: Double = 0.0,

    @SerialName("form_quality")
    val formQuality: String? = null,    // "excellent" | "good" | "needs_work"

    @SerialName("duration_minutes")
    val durationMinutes: Int = 0,       // DB stores minutes, not seconds

    val notes: String? = null,

    @SerialName("created_at")
    val createdAt: String? = null
)