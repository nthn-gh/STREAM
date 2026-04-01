package com.tech.stream.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Exercise(
    val id: String,

    val name: String,

    val description: String? = null,

    val category: String,               // "upper_body"|"lower_body"|"balance"|"flexibility"

    val difficulty: String,             // "easy" | "medium" | "hard"

    @SerialName("thumbnail_url")
    val thumbnailUrl: String? = null,

    val instructions: String? = null,

    @SerialName("duration_minutes")
    val durationMinutes: Int = 10,

    @SerialName("created_at")
    val createdAt: String? = null
)