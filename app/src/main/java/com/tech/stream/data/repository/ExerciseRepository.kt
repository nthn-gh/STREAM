package com.tech.stream.data.repository

import com.tech.stream.data.model.Exercise
import com.tech.stream.data.supabase.supabase         // ✅ top-level val
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order

class ExerciseRepository {

    suspend fun getAllExercises(): Result<List<Exercise>> {
        return try {
            val exercises = supabase
                .from("exercises")
                .select { order("name", Order.ASCENDING) }
                .decodeList<Exercise>()
            Result.success(exercises)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getExercisesByCategory(category: String): Result<List<Exercise>> {
        return try {
            val exercises = supabase
                .from("exercises")
                .select {
                    filter { eq("category", category) }
                    order("name", Order.ASCENDING)
                }
                .decodeList<Exercise>()
            Result.success(exercises)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getExerciseById(exerciseId: String): Result<Exercise> {
        return try {
            val exercise = supabase
                .from("exercises")
                .select {
                    filter { eq("id", exerciseId) }
                    limit(1)
                }
                .decodeSingle<Exercise>()
            Result.success(exercise)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getExercisesByIds(exerciseIds: Collection<String>): Result<List<Exercise>> {
        return try {
            if (exerciseIds.isEmpty()) return Result.success(emptyList())
            val exercises = getAllExercises().getOrThrow()
                .filter { it.id in exerciseIds }
            Result.success(exercises)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
