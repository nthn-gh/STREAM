package com.tech.stream.data.supabase

import com.tech.stream.data.model.Session
import com.tech.stream.util.UserFacingException
import com.tech.stream.util.UserMessages
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The JSON bodies of the app's PATCH requests, as real types.
 *
 * Never pass `mapOf("a" to "x", "b" to 1)` to `update(` or `insert(`: a map with values of different types
 * is a `Map<String, Any>` and kotlinx.serialization throws "Serializer for class 'Any' is not found" while
 * the body is built, before any request is sent. The app showed that as "Unexpected response from the
 * server" and could never complete, pause or resume a session. `RequestBodiesTest` encodes every body
 * here through the client's own serializer, and `RequestBodiesSourceRulesTest` bans a map with two or more
 * entries in `update(` / `insert(`.
 *
 * Fields have no default value on purpose: with `encodeDefaults` off a null default would be left out of
 * the body, and "clear this column" would silently not be sent.
 */
@Serializable
internal data class SessionCompletionBody(
    val status: String,
    @SerialName("duration_seconds") val durationSeconds: Int,
    @SerialName("completed_at") val completedAt: String
)

@Serializable
internal data class SessionStatusBody(
    val status: String,
    @SerialName("duration_seconds") val durationSeconds: Int
)

@Serializable
internal data class SessionResumeBody(
    val status: String,
    @SerialName("started_at") val startedAt: String
)

@Serializable
internal data class PlanExerciseUpdateBody(
    val sets: Int,
    val reps: Int,
    @SerialName("duration_seconds") val durationSeconds: Int,
    val difficulty: String?,
    @SerialName("special_instructions") val specialInstructions: String?
)

@Serializable
internal data class AlertResolveBody(
    val resolved: Boolean,
    @SerialName("resolved_at") val resolvedAt: String
)

/**
 * The row an update sent back (`select()` on the update). PostgREST answers an update that matched nothing
 * (row-level security hid the row, or the id is wrong) with success and an empty list; that is a failed
 * save, not a saved one, so it is turned into the normal error banner.
 */
internal fun requireUpdated(rows: List<Session>, what: String): Session =
    rows.firstOrNull()
        ?: throw UserFacingException(UserMessages.GENERIC, IllegalStateException("$what updated 0 rows"))
