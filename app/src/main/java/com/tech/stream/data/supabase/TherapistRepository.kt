package com.tech.stream.data.supabase

import com.tech.stream.data.model.Alert
import com.tech.stream.data.model.ExercisePlan
import com.tech.stream.data.model.PatientProfile
import com.tech.stream.data.model.ProgressMetric
import com.tech.stream.data.model.TherapistProfile
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class TherapistRepository {

    // ── Fetch therapist profile ────────────────────────────────────────
    suspend fun getTherapistProfile(userId: String): Result<TherapistProfile?> {
        return try {
            val result = supabase.from("therapist_profiles")
                .select { filter { eq("user_id", userId) }; limit(1) }
                .decodeList<TherapistProfile>()
            Result.success(result.firstOrNull())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ── Fetch all patients assigned to this therapist ──────────────────
    suspend fun getPatients(therapistId: String): Result<List<PatientProfile>> {
        return try {
            val plans = supabase.from("exercise_plans")
                .select { filter { eq("therapist_id", therapistId) } }
                .decodeList<ExercisePlan>()
            val patientIds = plans.map { it.patientId }.distinct()
            if (patientIds.isEmpty()) return Result.success(emptyList())

            val patients = supabase.from("patients")
                .select()
                .decodeList<PatientProfile>()
                .filter { it.id in patientIds }
            Result.success(patients)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ── Fetch unresolved alerts for therapist's patients ───────────────
    suspend fun getAlerts(therapistId: String): Result<List<Alert>> {
        return try {
            val plans = supabase.from("exercise_plans")
                .select { filter { eq("therapist_id", therapistId) } }
                .decodeList<ExercisePlan>()
            val patientIds = plans.map { it.patientId }.distinct()
            if (patientIds.isEmpty()) return Result.success(emptyList())

            val alerts = supabase.from("alerts")
                .select {
                    filter { eq("resolved", false) }
                    order("created_at", Order.DESCENDING)
                    limit(20)
                }
                .decodeList<Alert>()
                .filter { it.patientId in patientIds }
            Result.success(alerts)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ── Fetch active plans for a specific patient ──────────────────────
    suspend fun getPatientPlans(patientId: String): Result<List<ExercisePlan>> {
        return try {
            val plans = supabase.from("exercise_plans")
                .select {
                    filter { eq("patient_id", patientId) }
                    order("created_at", Order.DESCENDING)
                }
                .decodeList<ExercisePlan>()
            Result.success(plans)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ── Fetch single patient profile ───────────────────────────────────
    suspend fun getPatientById(patientId: String): Result<PatientProfile?> {
        return try {
            val result = supabase.from("patients")
                .select { filter { eq("id", patientId) }; limit(1) }
                .decodeList<PatientProfile>()
            Result.success(result.firstOrNull())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ── Fetch sessions for a patient ───────────────────────────────────
    suspend fun getPatientSessions(patientId: String): Result<List<PatientSession>> {
        return try {
            val sessions = supabase.from("sessions")
                .select {
                    filter { eq("patient_id", patientId) }
                    order("date", Order.DESCENDING)
                    limit(20)
                }
                .decodeList<PatientSession>()
            Result.success(sessions)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ── Fetch progress metrics for a patient ───────────────────────────
    suspend fun getPatientProgress(patientId: String): Result<List<ProgressMetric>> {
        return try {
            val metrics = supabase.from("progress_metrics")
                .select {
                    filter { eq("patient_id", patientId) }
                    order("date", Order.DESCENDING)
                    limit(14)
                }
                .decodeList<ProgressMetric>()           // ✅ from data.model
            Result.success(metrics.reversed())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ── Add session note ───────────────────────────────────────────────
    suspend fun addSessionNote(
        patientId: String,
        therapistId: String,
        note: String
    ): Result<Unit> {
        return try {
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

    // ── Resolve an alert ───────────────────────────────────────────────
    suspend fun resolveAlert(alertId: String): Result<Unit> {
        return try {
            supabase.from("alerts").update(
                mapOf("resolved" to true)
            ) { filter { eq("id", alertId) } }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

// ── Models ────────────────────────────────────────────────────────────
@Serializable                                            // ✅ now resolves
data class PatientSession(
    val id: String = "",
    @SerialName("patient_id") val patientId: String = "",
    @SerialName("exercise_id") val exerciseId: String = "",
    val date: String = "",
    @SerialName("sets_completed") val setsCompleted: Int = 0,
    @SerialName("reps_completed") val repsCompleted: Int = 0,
    @SerialName("accuracy_percent") val accuracyPercent: Double = 0.0,
    @SerialName("form_quality") val formQuality: String? = null,
    @SerialName("duration_minutes") val durationMinutes: Int = 0,
    val notes: String? = null
)

@Serializable                                            // ✅ now resolves
private data class SessionNoteInsert(
    @SerialName("patient_id") val patientId: String,
    @SerialName("therapist_id") val therapistId: String,
    val note: String
)