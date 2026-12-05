package com.tech.stream.data.model

import com.tech.stream.data.serialization.IntOrZeroSerializer
import com.tech.stream.data.serialization.StringListOrEmptySerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Exercise(
    val id: String = "",
    val name: String = "",
    val description: String? = null,
    val category: String = "",
    val difficulty: String = "",
    @SerialName("thumbnail_url") val thumbnailUrl: String? = null,
    val instructions: String? = null,
    @Serializable(with = StringListOrEmptySerializer::class)
    @SerialName("target_joints") val targetJoints: List<String> = emptyList(),
    @SerialName("video_url") val videoUrl: String? = null,
    /** Public URL of the animated demo (GIF); null = no demo yet. */
    @SerialName("demo_url") val demoUrl: String? = null,
    @Serializable(with = IntOrZeroSerializer::class)
    @SerialName("duration_seconds") val durationSeconds: Int = 0,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
) {
    val durationMinutes: Int
        get() = if (durationSeconds <= 0) 0 else kotlin.math.ceil(durationSeconds / 60.0).toInt()
}
