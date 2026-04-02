package com.tech.stream.data.repository

import com.tech.stream.data.model.ExercisePlan
import com.tech.stream.data.model.PatientProfile
import com.tech.stream.data.model.ProgressMetric
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import com.tech.stream.data.supabase.supabase

class PatientRepository {

    // ── Fetch patient profile by auth user ID ──────────────────────────
    suspend fun getPatientProfile(userId: String): Result<PatientProfile?> {
        return try {
            val result = supabase.from("patients")
                .select {
                    filter { eq("user_id", userId) }
                    limit(1)
                }
                .decodeList<PatientProfile>()
            Result.success(result.firstOrNull())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ── Fetch active exercise plan for patient ─────────────────────────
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
            Result.failure(e)
        }
    }

    // ── Fetch progress metrics for chart ───────────────────────────────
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

    // ── Update patient stats after session ─────────────────────────────
    suspend fun updatePatientStats(
        patientId: String,
        totalSessions: Int,
        lastSession: String
    ): Result<Unit> {
        return try {
            supabase.from("patients").update(
                mapOf(
                    "total_sessions" to totalSessions,
                    "last_session" to lastSession
                )
            ) {
                filter { eq("id", patientId) }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}