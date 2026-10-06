package com.tech.stream.data.model

/**
 * The signed-in patient's assigned therapist, as resolved server-side by the
 * `get_my_therapist()` RPC. [userId] is the therapist's auth/users id (what
 * `messages.receiver_id` references), not their therapist_profiles id.
 */
data class TherapistContact(
    val userId: String,
    val fullName: String
)
