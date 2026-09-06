package com.tech.stream.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TherapistProfile(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    val name: String = "",
    @SerialName("clinic_name") val clinicName: String? = null,
    @SerialName("license_number") val licenseNumber: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("email_alerts") val emailAlerts: Boolean = true,
    @SerialName("in_app_alerts") val inAppAlerts: Boolean = true,
    @SerialName("weekly_summary") val weeklySummary: Boolean = true,
    @SerialName("is_active") val isActive: Boolean = true,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class Alert(
    val id: String = "",
    @SerialName("patient_id") val patientId: String = "",
    val type: String = "",
    val priority: String = "",
    val message: String = "",
    val resolved: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("resolved_at") val resolvedAt: String? = null
)
