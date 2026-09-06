package com.tech.stream.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ExercisePlan(
    val id: String = "",
    @SerialName("patient_id") val patientId: String = "",
    @SerialName("therapist_id") val therapistId: String = "",
    val name: String = "",
    val status: String = "",
    @SerialName("start_date") val startDate: String? = null,
    @SerialName("end_date") val endDate: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)
