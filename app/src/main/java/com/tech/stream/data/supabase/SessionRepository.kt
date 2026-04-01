package com.tech.stream.data.supabase

import com.tech.stream.data.model.ExerciseSession         // ✅ from data.model
import com.tech.stream.data.model.ExerciseSessionInsert   // ✅ from data.model
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order

class SessionRepository {

    suspend fun saveSession(
        userId: String,
        exerciseName: String,
        repsCompleted: Int,
        targetReps: Int,
        durationSeconds: Int,
        completionPercent: Double,
        score: String
    ): Result<Unit> {
        return try {
            supabase.from("exercise_sessions").insert(
                ExerciseSessionInsert(
                    userId = userId,
                    exerciseName = exerciseName,
                    repsCompleted = repsCompleted,
                    targetReps = targetReps,
                    durationSeconds = durationSeconds,
                    completionPercent = completionPercent,
                    score = score
                )
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getRecentSessions(
        userId: String,
        limit: Int = 10
    ): Result<List<ExerciseSession>> {
        return try {
            val sessions = supabase.from("exercise_sessions")
                .select {
                    filter { eq("user_id", userId) }
                    order("created_at", Order.DESCENDING)
                    limit(limit.toLong())
                }
                .decodeList<ExerciseSession>()
            Result.success(sessions)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getSessionsThisWeek(userId: String): Result<List<ExerciseSession>> {
        return try {
            val sessions = supabase.from("exercise_sessions")
                .select {
                    filter { eq("user_id", userId) }
                    order("created_at", Order.DESCENDING)
                    limit(50)
                }
                .decodeList<ExerciseSession>()
            Result.success(sessions)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}