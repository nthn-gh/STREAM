package com.tech.stream.data.repository

import android.util.Log
import com.tech.stream.data.model.AssignedExercise
import com.tech.stream.data.model.Exercise
import com.tech.stream.data.model.ExercisePlan
import com.tech.stream.data.model.PatientProfile
import com.tech.stream.data.model.PatientAggregateUpdate
import com.tech.stream.data.model.PlanExercise
import com.tech.stream.data.model.ProgressMetric
import com.tech.stream.data.serialization.StringOrEmptySerializer
import com.tech.stream.data.supabase.supabase
import io.github.jan.supabase.postgrest.from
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
                return Result.failure(
                    IllegalStateException(
                        "Assigned exercise details are missing for: ${missingExerciseIds.joinToString(", ")}"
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

    suspend fun getTherapistUserId(therapistProfileId: String): Result<String?> {
        return try {
            val row = supabase.from("therapist_profiles")
                .select {
                    filter { eq("id", therapistProfileId) }
                    limit(1)
                }
                .decodeList<TherapistProfileUserIdRow>()
                .firstOrNull()
            Result.success(row?.userId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getConversationPartner(patientId: String): Result<UserSummary?> {
        return try {
            val patient = supabase.from("patients")
                .select {
                    filter { eq("id", patientId) }
                    limit(1)
                }
                .decodeList<PatientRow>()
                .firstOrNull()
                ?: return Result.success(null)

            val therapistId = patient.therapistId ?: return Result.success(null)
            Result.success(getUserById(therapistId))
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
        Log.e(TAG, message, cause)
        val detail = cause.message?.takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty()
        return AssignmentLoadException("$message$detail", cause)
    }

    private class AssignmentLoadException(
        message: String,
        cause: Throwable? = null
    ) : IllegalStateException(message, cause)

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
    @SerialName("adherence_rate") val adherenceRate: Int = 0,
    @SerialName("total_sessions") val totalSessions: Int = 0,
    @SerialName("avg_accuracy") val avgAccuracy: Double = 0.0,
    @SerialName("current_streak") val currentStreak: Int = 0,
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
private data class TherapistProfileUserIdRow(
    @SerialName("user_id") val userId: String? = null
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
