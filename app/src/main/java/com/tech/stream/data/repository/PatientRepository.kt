package com.tech.stream.data.repository

import android.util.Log
import com.tech.stream.data.model.AssignedExercise
import com.tech.stream.data.model.Exercise
import com.tech.stream.data.model.ExercisePlan
import com.tech.stream.data.model.PatientProfile
import com.tech.stream.data.model.PatientAggregateUpdate
import com.tech.stream.data.model.PlanExercise
import com.tech.stream.data.model.ProgressMetric
import com.tech.stream.data.model.TherapistContact
import com.tech.stream.data.serialization.StringOrEmptySerializer
import com.tech.stream.data.supabase.supabase
import com.tech.stream.util.SafeLog
import com.tech.stream.util.UserFacingException
import com.tech.stream.util.toUserMessage
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class PatientRepository {

    suspend fun getPatientProfile(userId: String): Result<PatientProfile?> {
        return try {
            val patient = supabase.from("patients")
                .select {
                    filter { eq("user_id", userId) }
                    limit(1)
                }
                .decodeList<PatientRow>()
                .firstOrNull()
                ?: return Result.success(null)

            val user = getUserById(userId) ?: return Result.success(patient.toDomain())
            Result.success(patient.toDomain(user))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAllPatients(): Result<List<PatientProfile>> {
        return try {
            val patients = supabase.from("patients")
                .select {
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<PatientRow>()

            val usersById = getAllUsers().associateBy { it.id }
            Result.success(
                patients.map { patient ->
                    patient.toDomain(usersById[patient.userId])
                }.sortedBy { it.fullName.ifBlank { it.email } }
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getActiveExercisePlan(patientId: String): Result<ExercisePlan?> {
        return try {
            val result = supabase.from("exercise_plans")
                .select {
                    filter {
                        eq("patient_id", patientId)
                        eq("status", "active")
                    }
                    order("created_at", Order.DESCENDING)
                    limit(1)
                }
                .decodeList<ExercisePlan>()
            Result.success(result.firstOrNull())
        } catch (e: Exception) {
            Result.failure(
                assignmentError(
                    "Failed to load active plan from public.exercise_plans for patient_id=$patientId",
                    e
                )
            )
        }
    }

    suspend fun getPlanExercises(planId: String): Result<List<PlanExercise>> {
        return try {
            val planExercises = supabase.from("plan_exercises")
                .select {
                    filter { eq("plan_id", planId) }
                    order("order", Order.ASCENDING)
                }
                .decodeList<PlanExercise>()
            Result.success(planExercises)
        } catch (e: Exception) {
            Result.failure(
                assignmentError(
                    "Failed to load plan rows from public.plan_exercises for plan_id=$planId",
                    e
                )
            )
        }
    }

    suspend fun getAssignedExercises(patientId: String): Result<List<AssignedExercise>> {
        return getPatientAssignment(patientId).mapCatching { it.assignedExercises }
    }

    suspend fun getPatientAssignment(patientId: String): Result<PatientAssignment> {
        return try {
            val activePlan = getActiveExercisePlan(patientId).getOrThrow()
                ?: return Result.success(PatientAssignment())

            val planExercises = getPlanExercises(activePlan.id).getOrThrow()
            if (planExercises.isEmpty()) {
                return Result.success(
                    PatientAssignment(
                        activePlan = activePlan,
                        assignedExercises = emptyList()
                    )
                )
            }

            val exercises = getExercisesByIds(planExercises.map { it.exerciseId }).getOrThrow()

            val missingExerciseIds = planExercises
                .map { it.exerciseId }
                .filterNot { it in exercises.keys }
                .distinct()
            if (missingExerciseIds.isNotEmpty()) {
                Log.w(TAG, "Assigned exercise details are missing for: ${missingExerciseIds.joinToString(", ")}")
                return Result.failure(
                    UserFacingException(
                        "Some of your assigned exercises are unavailable. Ask your therapist to check your plan."
                    )
                )
            }

            val assignedExercises = planExercises.mapNotNull { planExercise ->
                val exercise = exercises[planExercise.exerciseId] ?: return@mapNotNull null
                AssignedExercise(
                    planId = activePlan.id,
                    planExerciseId = planExercise.id,
                    exerciseId = exercise.id,
                    exerciseName = exercise.name,
                    description = exercise.description,
                    instructions = exercise.instructions,
                    category = exercise.category,
                    difficulty = planExercise.difficulty ?: exercise.difficulty,
                    thumbnailUrl = exercise.thumbnailUrl,
                    targetJoints = exercise.targetJoints,
                    videoUrl = exercise.videoUrl,
                    demoUrl = exercise.demoUrl,
                    sets = planExercise.sets,
                    reps = planExercise.reps,
                    durationSeconds = planExercise.durationSeconds,
                    romMinDegrees = planExercise.romMinDegrees,
                    romMaxDegrees = planExercise.romMaxDegrees,
                    specialInstructions = planExercise.specialInstructions,
                    orderIndex = planExercise.orderIndex
                )
            }

            Result.success(
                PatientAssignment(
                    activePlan = activePlan,
                    assignedExercises = assignedExercises.sortedBy { it.orderIndex }
                )
            )
        } catch (e: Exception) {
            Result.failure(
                if (e is AssignmentLoadException) e
                else assignmentError(
                    "Failed to assemble assignment from public.exercise_plans, public.plan_exercises, and public.exercises for patient_id=$patientId",
                    e
                )
            )
        }
    }

    suspend fun getProgressMetrics(
        patientId: String,
        limit: Int = 14
    ): Result<List<ProgressMetric>> {
        return try {
            val metrics = supabase.from("progress_metrics")
                .select {
                    filter { eq("patient_id", patientId) }
                    order("date", Order.DESCENDING)
                    limit(limit.toLong())
                }
                .decodeList<ProgressMetric>()
            Result.success(metrics.reversed()) // oldest → newest for chart
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePatientStats(
        patientId: String,
        update: PatientAggregateUpdate
    ): Result<Unit> {
        return try {
            supabase.from("patients").update(update) {
                filter { eq("id", patientId) }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePatientSetting(
        patientId: String,
        column: String,
        enabled: Boolean
    ): Result<Unit> {
        return try {
            supabase.from("patients").update(mapOf(column to enabled)) {
                filter { eq("id", patientId) }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Resolves the signed-in patient's assigned therapist through the
     * `get_my_therapist()` RPC. RLS hides therapist_profiles and other users'
     * rows from patients, so this cannot be a direct table read. Success with
     * null means the server returned no therapist for this patient.
     */
    suspend fun getMyTherapist(): Result<TherapistContact?> {
        return try {
            val row = supabase.postgrest.rpc("get_my_therapist")
                .decodeList<MyTherapistRow>()
                .firstOrNull()
            Result.success(row?.let { TherapistContact(userId = it.userId, fullName = it.fullName) })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun getAllUsers(): List<UserSummary> {
        return supabase.from("users")
            .select()
            .decodeList<UserSummary>()
    }

    private suspend fun getExercisesByIds(
        exerciseIds: Collection<String>
    ): Result<Map<String, Exercise>> {
        return try {
            val uniqueIds = exerciseIds
                .map(String::trim)
                .filter(String::isNotBlank)
                .distinct()

            if (uniqueIds.isEmpty()) return Result.success(emptyMap())

            val exercises = try {
                supabase.from("exercises")
                    .select {
                        filter { isIn("id", uniqueIds) }
                    }
                    .decodeList<Exercise>()
            } catch (e: Exception) {
                throw assignmentError(
                    "Failed to decode public.exercises for ids=${uniqueIds.joinToString()}. Check nullable fields such as target_joints and duration_seconds",
                    e
                )
            }

            Result.success(exercises.associateBy { it.id })
        } catch (e: Exception) {
            Result.failure(
                if (e is AssignmentLoadException) e
                else assignmentError(
                    "Failed to fetch assigned exercise rows from public.exercises",
                    e
                )
            )
        }
    }

    private suspend fun getUserById(userId: String): UserSummary? {
        return supabase.from("users")
            .select {
                filter { eq("id", userId) }
                limit(1)
            }
            .decodeList<UserSummary>()
            .firstOrNull()
    }

    private fun assignmentError(message: String, cause: Throwable): AssignmentLoadException {
        SafeLog.warn(TAG, message, cause)
        return AssignmentLoadException(cause.toUserMessage(), cause)
    }

    /** Carries only the friendly text; the table names, ids and raw cause stay in the (sanitized) log. */
    private class AssignmentLoadException(
        userMessage: String,
        cause: Throwable? = null
    ) : UserFacingException(userMessage, cause)

    companion object {
        private const val TAG = "PatientRepository"
    }
}

@Serializable
private data class PatientRow(
    val id: String = "",
    @SerialName("user_id") val userId: String? = null,
    val name: String = "",
    val email: String = "",
    @SerialName("therapist_id") val therapistId: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val age: Int? = null,
    @SerialName("stroke_type") val strokeType: String? = null,
    val condition: String? = null,
    @SerialName("enrolled_date") val enrolledDate: String? = null,
    val status: String = "active",
    @SerialName("last_session") val lastSession: String? = null,
    @SerialName("adherence_rate") val adherenceRate: Int? = null,
    @SerialName("total_sessions") val totalSessions: Int? = null,
    @SerialName("avg_accuracy") val avgAccuracy: Double? = null,
    @SerialName("current_streak") val currentStreak: Int? = null,
    @SerialName("reminders_enabled") val remindersEnabled: Boolean = true,
    @SerialName("session_summaries_enabled") val sessionSummariesEnabled: Boolean = true,
    @SerialName("therapist_messages_enabled") val therapistMessagesEnabled: Boolean = true,
    @SerialName("weekly_reports_enabled") val weeklyReportsEnabled: Boolean = false,
    @SerialName("haptic_feedback_enabled") val hapticFeedbackEnabled: Boolean = true,
    @SerialName("voice_guidance_enabled") val voiceGuidanceEnabled: Boolean = false,
    @SerialName("high_contrast_enabled") val highContrastEnabled: Boolean = false,
    @SerialName("large_text_enabled") val largeTextEnabled: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
) {
    fun toDomain(user: UserSummary? = null): PatientProfile {
        val resolvedFullName = user?.fullName?.ifBlank { name }.orEmpty().ifBlank { name }
        return PatientProfile(
            id = id,
            userId = userId,
            therapistId = therapistId,
            fullName = resolvedFullName,
            email = user?.email ?: email,
            avatarUrl = avatarUrl,
            age = age,
            strokeType = strokeType,
            condition = condition,
            enrolledDate = enrolledDate,
            status = status,
            lastSession = lastSession,
            adherenceRate = adherenceRate,
            totalSessions = totalSessions,
            avgAccuracy = avgAccuracy,
            currentStreak = currentStreak,
            remindersEnabled = remindersEnabled,
            sessionSummariesEnabled = sessionSummariesEnabled,
            therapistMessagesEnabled = therapistMessagesEnabled,
            weeklyReportsEnabled = weeklyReportsEnabled,
            hapticFeedbackEnabled = hapticFeedbackEnabled,
            voiceGuidanceEnabled = voiceGuidanceEnabled,
            highContrastEnabled = highContrastEnabled,
            largeTextEnabled = largeTextEnabled,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }
}

@Serializable
private data class MyTherapistRow(
    @SerialName("user_id") val userId: String,
    @Serializable(with = StringOrEmptySerializer::class)
    @SerialName("full_name") val fullName: String = ""
)

@Serializable
data class UserSummary(
    val id: String = "",
    val email: String = "",
    @Serializable(with = StringOrEmptySerializer::class)
    @SerialName("full_name") val fullName: String = "",
    val role: String = ""
)

data class PatientAssignment(
    val activePlan: ExercisePlan? = null,
    val assignedExercises: List<AssignedExercise> = emptyList()
)
