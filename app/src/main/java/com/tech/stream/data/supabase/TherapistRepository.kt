package com.tech.stream.data.supabase

import com.tech.stream.data.model.Alert
import com.tech.stream.data.model.AssignedExercise
import com.tech.stream.data.model.Exercise
import com.tech.stream.data.model.ExercisePlan
import com.tech.stream.data.model.PlanExercise
import com.tech.stream.data.model.PlanExerciseRow
import com.tech.stream.data.model.PatientProfile
import com.tech.stream.data.model.ProgressMetric
import com.tech.stream.data.model.Session
import com.tech.stream.data.model.SessionLog
import com.tech.stream.data.model.SessionWithExercise
import com.tech.stream.data.model.TherapistProfile
import com.tech.stream.util.UserFacingException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID

class TherapistRepository {

    suspend fun getTherapistProfile(userId: String): Result<TherapistProfile?> {
        return try {
            val result = supabase.from("therapist_profiles")
                .select {
                    filter { eq("user_id", userId) }
                    limit(1)
                }
                .decodeList<TherapistProfile>()
            Result.success(result.firstOrNull())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getPatients(therapistId: String): Result<List<PatientProfile>> {
        return try {
            val patients = supabase.from("patients")
                .select {
                    filter { eq("therapist_id", therapistId) }
                    order("name", Order.ASCENDING)
                }
                .decodeList<PatientProfile>()
            Result.success(patients)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAlerts(therapistId: String): Result<List<Alert>> {
        return try {
            val patientIds = getManagedPatientIds(therapistId)
            if (patientIds.isEmpty()) return Result.success(emptyList())

            val alerts = supabase.from("alerts")
                .select {
                    filter {
                        eq("resolved", false)
                        isIn("patient_id", patientIds.toList())
                    }
                    order("created_at", Order.DESCENDING)
                    limit(20)
                }
                .decodeList<Alert>()

            Result.success(alerts)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getPatientPlans(patientId: String, therapistId: String): Result<List<ExercisePlan>> {
        return try {
            if (!isManagedPatient(therapistId, patientId)) {
                return Result.success(emptyList())
            }

            val plans = supabase.from("exercise_plans")
                .select {
                    filter {
                        eq("patient_id", patientId)
                        eq("therapist_id", therapistId)
                    }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<ExercisePlan>()

            Result.success(plans)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAvailableExercises(): Result<List<Exercise>> {
        return try {
            val exercises = supabase.from("exercises")
                .select {
                    order("name", Order.ASCENDING)
                }
                .decodeList<Exercise>()
            Result.success(exercises)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAssignedExercises(
        patientId: String,
        therapistId: String
    ): Result<List<AssignedExercise>> {
        return try {
            val activePlan = getPatientPlans(patientId, therapistId)
                .getOrThrow()
                .firstOrNull { it.status == "active" }
                ?: return Result.success(emptyList())

            val planExercises = supabase.from("plan_exercises")
                .select {
                    filter { eq("plan_id", activePlan.id) }
                    order("order", Order.ASCENDING)
                }
                .decodeList<PlanExerciseRow>()

            if (planExercises.isEmpty()) return Result.success(emptyList())

            val exercises = getAvailableExercises().getOrThrow().associateBy { it.id }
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

            Result.success(assignedExercises.sortedBy { it.orderIndex })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getPatientById(patientId: String, therapistId: String): Result<PatientProfile?> {
        return try {
            if (!isManagedPatient(therapistId, patientId)) {
                return Result.success(null)
            }

            val result = supabase.from("patients")
                .select {
                    filter { eq("id", patientId) }
                    limit(1)
                }
                .decodeList<PatientProfile>()

            Result.success(result.firstOrNull())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getPatientSessions(
        patientId: String,
        therapistId: String
    ): Result<List<SessionWithExercise>> {
        return try {
            if (!isManagedPatient(therapistId, patientId)) {
                return Result.success(emptyList())
            }

            val sessions = supabase.from("sessions")
                .select {
                    filter { eq("patient_id", patientId) }
                    order("started_at", Order.DESCENDING)
                    limit(20)
                }
                .decodeList<Session>()

            if (sessions.isEmpty()) return Result.success(emptyList())

            val sessionIds = sessions.map { it.id }.toSet()
            val planIds = sessions.mapNotNull { it.planId }.toSet()
            val exerciseIds = sessions.mapNotNull { it.exerciseId }.toSet()

            val logsBySessionId = supabase.from("session_logs")
                .select {
                    filter { isIn("session_id", sessionIds.toList()) }
                    order("created_at", Order.DESCENDING)
                    limit((sessions.size * 4).toLong())
                }
                .decodeList<SessionLog>()
                .filter { it.sessionId in sessionIds }
                .groupBy { it.sessionId }
                .mapValues { (_, logs) -> logs.first() }

            val exercisesById = getAvailableExercises()
                .getOrThrow()
                .associateBy { it.id }

            val planExercisesByAssignment = if (planIds.isNotEmpty() && exerciseIds.isNotEmpty()) {
                supabase.from("plan_exercises")
                    .select {
                        filter { isIn("plan_id", planIds.toList()) }
                        order("order", Order.ASCENDING)
                    }
                    .decodeList<PlanExercise>()
                    .filter { pe -> pe.planId in planIds && pe.exerciseId in exerciseIds }
                    .groupBy { pe -> pe.planId to pe.exerciseId }
                    .mapValues { (_, planExercises) -> planExercises.first() }
            } else {
                emptyMap()
            }

            Result.success(
                sessions.map { session ->
                    val log = logsBySessionId[session.id]
                    val resolvedExerciseId = session.exerciseId.orEmpty()
                    val resolvedPlanId = session.planId.orEmpty()
                    val assignedPlanExercise = if (resolvedPlanId.isNotBlank() && resolvedExerciseId.isNotBlank()) {
                        planExercisesByAssignment[resolvedPlanId to resolvedExerciseId]
                    } else {
                        null
                    }
                    SessionWithExercise(
                        id = session.id,
                        patientId = session.patientId,
                        planId = resolvedPlanId,
                        exerciseId = resolvedExerciseId,
                        exerciseName = exercisesById[resolvedExerciseId]?.name ?: "Exercise",
                        startedAt = session.startedAt,
                        completedAt = session.completedAt,
                        status = session.status,
                        repsCompleted = log?.repsCompleted ?: 0,
                        targetReps = assignedPlanExercise?.reps ?: 0,
                        accuracyScore = log?.accuracyScore ?: 0.0,
                        notes = log?.notes,
                        durationSeconds = session.durationSeconds
                    )
                }
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getPatientProgress(
        patientId: String,
        therapistId: String
    ): Result<List<ProgressMetric>> {
        return try {
            if (!isManagedPatient(therapistId, patientId)) {
                return Result.success(emptyList())
            }

            val metrics = supabase.from("progress_metrics")
                .select {
                    filter { eq("patient_id", patientId) }
                    order("date", Order.DESCENDING)
                    limit(14)
                }
                .decodeList<ProgressMetric>()

            Result.success(metrics.reversed())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addSessionNote(
        patientId: String,
        therapistId: String,
        note: String
    ): Result<Unit> {
        return try {
            if (!isManagedPatient(therapistId, patientId)) {
                return Result.failure(UserFacingException("This patient isn't assigned to you."))
            }

            supabase.from("session_notes").insert(
                SessionNoteInsert(
                    patientId = patientId,
                    therapistId = therapistId,
                    note = note
                )
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun assignExerciseToPatient(
        patientId: String,
        therapistId: String,
        exerciseId: String,
        sets: Int,
        reps: Int,
        durationMinutes: Int,
        difficulty: String,
        specialInstructions: String?
    ): Result<Unit> {
        return try {
            val activePlan = getOrCreateActivePlan(patientId, therapistId)
            val existingPlanExercises = supabase.from("plan_exercises")
                .select {
                    filter { eq("plan_id", activePlan.id) }
                    order("order", Order.ASCENDING)
                }
                .decodeList<PlanExerciseRow>()

            val matchingExercise = existingPlanExercises.firstOrNull { it.exerciseId == exerciseId }

            if (matchingExercise != null) {
                supabase.from("plan_exercises").update(
                    mapOf(
                        "sets" to sets,
                        "reps" to reps,
                        "duration_seconds" to durationMinutes * 60,
                        "difficulty" to difficulty,
                        "special_instructions" to specialInstructions
                    )
                ) {
                    filter { eq("id", matchingExercise.id) }
                }
            } else {
                supabase.from("plan_exercises").insert(
                    PlanExerciseInsert(
                        id = UUID.randomUUID().toString(),
                        planId = activePlan.id,
                        exerciseId = exerciseId,
                        sets = sets,
                        reps = reps,
                        durationSeconds = durationMinutes * 60,
                        difficulty = difficulty,
                        specialInstructions = specialInstructions,
                        orderIndex = (existingPlanExercises.maxOfOrNull { it.orderIndex } ?: -1) + 1
                    )
                )
            }

            supabase.from("exercise_plans").update(
                mapOf("updated_at" to OffsetDateTime.now().toString())
            ) {
                filter { eq("id", activePlan.id) }
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resolveAlert(alertId: String): Result<Unit> {
        return try {
            supabase.from("alerts").update(
                mapOf(
                    "resolved" to true,
                    "resolved_at" to OffsetDateTime.now().toString()
                )
            ) {
                filter { eq("id", alertId) }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun getOrCreateActivePlan(patientId: String, therapistId: String): ExercisePlan {
        val existingPlan = supabase.from("exercise_plans")
            .select {
                filter {
                    eq("patient_id", patientId)
                    eq("therapist_id", therapistId)
                    eq("status", "active")
                }
                order("created_at", Order.DESCENDING)
                limit(1)
            }
            .decodeList<ExercisePlan>()
            .firstOrNull()

        if (existingPlan != null) return existingPlan

        val today = LocalDate.now()
        val newPlan = ExercisePlanInsert(
            id = UUID.randomUUID().toString(),
            patientId = patientId,
            therapistId = therapistId,
            name = "Assigned Rehabilitation Plan",
            startDate = today.toString(),
            endDate = today.plusWeeks(4).toString(),
            status = "active"
        )

        supabase.from("exercise_plans").insert(newPlan)

        return ExercisePlan(
            id = newPlan.id,
            patientId = newPlan.patientId,
            therapistId = newPlan.therapistId,
            name = newPlan.name,
            startDate = newPlan.startDate,
            endDate = newPlan.endDate,
            status = newPlan.status
        )
    }

    private suspend fun getManagedPatientIds(therapistId: String): Set<String> {
        return supabase.from("patients")
            .select {
                filter { eq("therapist_id", therapistId) }
            }
            .decodeList<PatientProfile>()
            .map { it.id }
            .toSet()
    }

    private suspend fun isManagedPatient(therapistId: String, patientId: String): Boolean {
        return patientId in getManagedPatientIds(therapistId)
    }
}

@Serializable
private data class SessionNoteInsert(
    @SerialName("patient_id") val patientId: String,
    @SerialName("therapist_id") val therapistId: String,
    val note: String
)

@Serializable
private data class ExercisePlanInsert(
    val id: String,
    @SerialName("patient_id") val patientId: String,
    @SerialName("therapist_id") val therapistId: String,
    val name: String,
    @SerialName("start_date") val startDate: String,
    @SerialName("end_date") val endDate: String,
    val status: String
)

@Serializable
private data class PlanExerciseInsert(
    val id: String,
    @SerialName("plan_id") val planId: String,
    @SerialName("exercise_id") val exerciseId: String,
    val sets: Int,
    val reps: Int,
    @SerialName("duration_seconds") val durationSeconds: Int,
    val difficulty: String,
    @SerialName("special_instructions") val specialInstructions: String?,
    @SerialName("order") val orderIndex: Int
)
