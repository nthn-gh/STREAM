package com.tech.stream.data.supabase

import com.tech.stream.data.model.Exercise
import com.tech.stream.data.model.PlanExercise
import com.tech.stream.data.model.Session
import com.tech.stream.data.model.SessionHistoryItem
import com.tech.stream.data.model.SessionLog
import com.tech.stream.ml.SessionReplayRecording
import com.tech.stream.media.SessionVideoFile
import com.tech.stream.media.isSessionVideoWithinSizeLimit
import com.tech.stream.media.withVideoFileCleanup
import com.tech.stream.util.SafeLog
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID

class SessionRepository(private val client: SupabaseClient = supabase) {

    suspend fun startSession(
        patientId: String,
        planId: String,
        exerciseId: String
    ): Result<Session> {
        return try {
            val now = OffsetDateTime.now().toString()
            val existingPausedSession = client.from("sessions")
                .select {
                    filter {
                        eq("patient_id", patientId)
                        eq("plan_id", planId)
                        eq("exercise_id", exerciseId)
                        eq("status", STATUS_PAUSED)
                    }
                    order("started_at", Order.DESCENDING)
                    limit(1)
                }
                .decodeList<Session>()
                .firstOrNull()

            if (existingPausedSession != null) {
                val resumedStartedAt = existingPausedSession.startedAt ?: now
                client.from("sessions").update(
                    SessionResumeBody(status = STATUS_IN_PROGRESS, startedAt = resumedStartedAt)
                ) {
                    filter { eq("id", existingPausedSession.id) }
                }
                return Result.success(
                    existingPausedSession.copy(
                        startedAt = resumedStartedAt,
                        status = STATUS_IN_PROGRESS
                    )
                )
            }

            val session = SessionInsertPayload(
                id = UUID.randomUUID().toString(),
                patientId = patientId,
                planId = planId,
                exerciseId = exerciseId,
                startedAt = now,
                status = STATUS_IN_PROGRESS,
                durationSeconds = 0
            )
            client.from("sessions").insert(session)
            Result.success(
                Session(
                    id = session.id,
                    patientId = session.patientId,
                    planId = session.planId,
                    exerciseId = session.exerciseId,
                    startedAt = session.startedAt,
                    status = session.status,
                    durationSeconds = session.durationSeconds
                )
            )
        } catch (e: Exception) {
            SafeLog.warn(
                TAG,
                "Failed to start or reuse session for patient_id=$patientId, plan_id=$planId, exercise_id=$exerciseId",
                e
            )
            Result.failure(e)
        }
    }

    suspend fun pauseSession(sessionId: String, durationSeconds: Int): Result<Unit> {
        return updateSessionStatus(
            sessionId = sessionId,
            status = STATUS_PAUSED,
            durationSeconds = durationSeconds
        )
    }

    suspend fun resumeSession(sessionId: String, durationSeconds: Int): Result<Unit> {
        return updateSessionStatus(
            sessionId = sessionId,
            status = STATUS_IN_PROGRESS,
            durationSeconds = durationSeconds
        )
    }

    suspend fun completeSession(
        sessionId: String,
        exerciseId: String,
        repsCompleted: Int,
        durationSeconds: Int,
        rangeOfMotion: Double?,
        accuracyScore: Double,
        notes: String?,
        validationStatus: String,
        validationReason: String
    ): Result<Unit> {
        return try {
            val completedAt = OffsetDateTime.now().toString()
            // select() asks for the updated row back: no row means nothing was saved (see requireUpdated)
            val updated = client.from("sessions").update(
                SessionCompletionBody(status = STATUS_COMPLETED, durationSeconds = durationSeconds, completedAt = completedAt)
            ) {
                select()
                filter { eq("id", sessionId) }
            }.decodeList<Session>()
            requireUpdated(updated, "completeSession")

            client.from("session_logs").insert(
                SessionLogInsertPayload(
                    id = UUID.randomUUID().toString(),
                    sessionId = sessionId,
                    exerciseId = exerciseId,
                    repsCompleted = repsCompleted,
                    accuracyScore = accuracyScore,
                    rangeOfMotion = rangeOfMotion,
                    notes = notes,
                    validationStatus = validationStatus,
                    validationReason = validationReason,
                    createdAt = completedAt
                )
            )

            Result.success(Unit)
        } catch (e: Exception) {
            SafeLog.warn(TAG, "completeSession failed (session=$sessionId)", e)
            Result.failure(e)
        }
    }

    /** Optional upload after a successful session save. Patient INSERT must not request a row back. */
    suspend fun saveReplay(sessionId: String, recording: SessionReplayRecording): Result<Unit> {
        return try {
            require(recording.payload.isWithinLimits(recording.durationMs)) { "Replay exceeds its bounds" }
            client.from("session_replays").insert(
                SessionReplayInsertPayload(
                    sessionId = sessionId,
                    consentVersion = "skeleton-replay-v1",
                    consentedAt = recording.consentedAt,
                    modelName = "pose_landmarker_heavy.task",
                    frameCount = recording.frameCount,
                    durationMs = recording.durationMs,
                    payload = recording.payload
                )
            )
            Result.success(Unit)
        } catch (e: Exception) {
            SafeLog.warn(TAG, "Replay insert failed (session=$sessionId)", e)
            Result.failure(e)
        }
    }

    /** The session row was saved first. Storage is written before metadata so history never lists an unuploaded video. */
    internal suspend fun saveVideo(sessionId: String, patientId: String, video: SessionVideoFile): Result<Unit> {
        return withVideoFileCleanup(video.file) { try {
            require(isSessionVideoWithinSizeLimit(video.file)) { "Video exceeds 5 MB" }
            val path = "$patientId/$sessionId.mp4"
            var uploaded = false
            for (attempt in 0..2) {
                try {
                    client.storage.from("session-videos").upload(path, video.file.readBytes()) {
                        upsert = false
                        contentType = ContentType.parse("video/mp4")
                    }
                    uploaded = true
                    break
                } catch (error: IOException) {
                    if (attempt == 2) throw error
                    delay(300L * (attempt + 1))
                }
            }
            check(uploaded) { "Video upload did not complete" }
            client.from("session_videos").insert(
                SessionVideoInsertPayload(sessionId, patientId, path, video.durationMs,
                    video.sizeBytes, video.width, video.height)
            )
            Result.success(Unit)
        } catch (error: Exception) {
            SafeLog.warn(TAG, "Video upload failed (session=$sessionId)", error)
            Result.failure(error)
        } }
    }

    suspend fun getRecentSessions(
        patientId: String,
        limit: Int = 10
    ): Result<List<SessionHistoryItem>> {
        return try {
            val sessions = client.from("sessions")
                .select {
                    filter { eq("patient_id", patientId) }
                    order("started_at", Order.DESCENDING)
                    limit(limit.toLong())
                }
                .decodeList<Session>()

            Result.success(buildHistory(sessions))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getSessionsThisWeek(patientId: String): Result<List<SessionHistoryItem>> {
        return try {
            val sessions = getRecentSessions(patientId, limit = 50).getOrThrow()
            val weekStart = LocalDate.now().minusDays(6)
            Result.success(
                sessions.filter { item ->
                    val date = item.completedAt ?: item.startedAt ?: return@filter false
                    runCatching { LocalDate.parse(date.take(10)) }
                        .getOrNull()
                        ?.let { !it.isBefore(weekStart) } == true
                }
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getRecentSyncedSessions(
        patientId: String,
        limit: Int = 20
    ): Result<List<SessionHistoryItem>> = getRecentSessions(patientId, limit)

    suspend fun getCompletedExerciseIdsToday(patientId: String): Result<Set<String>> {
        return getRecentSessions(patientId, limit = 50).mapCatching { sessions ->
            val today = LocalDate.now()
            sessions
                .filter { session ->
                    val timestamp = session.completedAt ?: session.startedAt ?: return@filter false
                    runCatching { LocalDate.parse(timestamp.take(10)) }.getOrNull() == today
                }
                .filter { it.status == STATUS_COMPLETED }
                .mapNotNull { it.exerciseId.takeIf(String::isNotBlank) }
                .toSet()
        }
    }

    private suspend fun updateSessionStatus(
        sessionId: String,
        status: String,
        durationSeconds: Int
    ): Result<Unit> {
        return try {
            val updated = client.from("sessions").update(
                SessionStatusBody(status = status, durationSeconds = durationSeconds)
            ) {
                select()
                filter { eq("id", sessionId) }
            }.decodeList<Session>()
            requireUpdated(updated, "updateSessionStatus($status)")
            Result.success(Unit)
        } catch (e: Exception) {
            // nobody waits for pause and resume (they are instant for the patient), so the cause is logged
            SafeLog.warn(TAG, "updateSessionStatus($status) failed (session=$sessionId)", e)
            Result.failure(e)
        }
    }

    private suspend fun buildHistory(sessions: List<Session>): List<SessionHistoryItem> {
        if (sessions.isEmpty()) return emptyList()

        val sessionIds = sessions.map { it.id }.toSet()
        val planIds = sessions.mapNotNull { it.planId }.toSet()
        val exerciseIds = sessions.mapNotNull { it.exerciseId }.toSet()

        val logsBySessionId = client.from("session_logs")
            .select {
                filter { isIn("session_id", sessionIds.toList()) }
                order("created_at", Order.DESCENDING)
                limit((sessions.size * 4).toLong())
            }
            .decodeList<SessionLog>()
            .filter { it.sessionId in sessionIds }
            .groupBy { it.sessionId }
            .mapValues { (_, sessionLogs) -> sessionLogs.first() }

        val exercisesById = client.from("exercises")
            .select()
            .decodeList<Exercise>()
            .associateBy { it.id }

        val planExercisesByAssignment = client.from("plan_exercises")
            .select {
                filter { isIn("plan_id", planIds.toList()) }
                order("order", Order.ASCENDING)
            }
            .decodeList<PlanExercise>()
            .filter { planExercise ->
                planExercise.planId in planIds && planExercise.exerciseId in exerciseIds
            }
            .groupBy { planExercise -> planExercise.planId to planExercise.exerciseId }
            .mapValues { (_, planExercises) -> planExercises.first() }

        return sessions.map { session ->
            val log = logsBySessionId[session.id]
            val resolvedExerciseId = session.exerciseId ?: log?.exerciseId.orEmpty()
            val resolvedPlanId = session.planId.orEmpty()
            val assignedPlanExercise = if (resolvedPlanId.isNotBlank() && resolvedExerciseId.isNotBlank()) {
                planExercisesByAssignment[resolvedPlanId to resolvedExerciseId]
            } else {
                null
            }
            val exercise = exercisesById[resolvedExerciseId]

            SessionHistoryItem(
                id = session.id,
                patientId = session.patientId,
                planId = resolvedPlanId,
                exerciseId = resolvedExerciseId,
                exerciseName = exercise?.name ?: "Exercise",
                startedAt = session.startedAt,
                completedAt = session.completedAt,
                status = session.status.orEmpty(),
                repsCompleted = log?.repsCompleted ?: 0,
                targetReps = assignedPlanExercise?.reps ?: 0,
                accuracyScore = log?.accuracyScore,
                rangeOfMotion = log?.rangeOfMotion,
                notes = log?.notes,
                durationSeconds = session.durationSeconds
            )
        }
    }

    companion object {
        private const val TAG = "SessionRepository"
        const val STATUS_IN_PROGRESS = "in_progress"
        const val STATUS_PAUSED = "paused"
        const val STATUS_COMPLETED = "completed"
    }
}

@Serializable
private data class SessionInsertPayload(
    val id: String,
    @SerialName("patient_id") val patientId: String,
    @SerialName("plan_id") val planId: String?,
    @SerialName("exercise_id") val exerciseId: String?,
    @SerialName("started_at") val startedAt: String,
    val status: String,
    @SerialName("duration_seconds") val durationSeconds: Int
)

@Serializable
private data class SessionLogInsertPayload(
    val id: String,
    @SerialName("session_id") val sessionId: String,
    @SerialName("exercise_id") val exerciseId: String,
    @SerialName("reps_completed") val repsCompleted: Int,
    @SerialName("accuracy_score") val accuracyScore: Double,
    @SerialName("range_of_motion") val rangeOfMotion: Double?,
    val notes: String?,
    @SerialName("validation_status") val validationStatus: String,
    @SerialName("validation_reason") val validationReason: String,
    @SerialName("created_at") val createdAt: String
)

@Serializable
private data class SessionReplayInsertPayload(
    @SerialName("session_id") val sessionId: String,
    @SerialName("consent_version") val consentVersion: String,
    @SerialName("consented_at") val consentedAt: String,
    @SerialName("model_name") val modelName: String,
    @SerialName("frame_count") val frameCount: Int,
    @SerialName("duration_ms") val durationMs: Int,
    val payload: com.tech.stream.ml.ReplayPayload
)

@Serializable
private data class SessionVideoInsertPayload(
    @SerialName("session_id") val sessionId: String,
    @SerialName("patient_id") val patientId: String,
    @SerialName("storage_path") val storagePath: String,
    @SerialName("duration_ms") val durationMs: Int,
    @SerialName("size_bytes") val sizeBytes: Int,
    val width: Int,
    val height: Int
)
