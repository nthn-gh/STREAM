package com.tech.stream.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Notification(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "",       // session_reminder | therapist_message | plan_updated | achievement
    val read: Boolean = false,
    @SerialName("created_at") val createdAt: String = ""
)