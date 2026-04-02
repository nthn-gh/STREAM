package com.tech.stream.data.supabase

import com.tech.stream.data.model.UserRole
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class UserRow(
    val id: String,
    val email: String,
    val role: String
)

@Serializable
private data class PatientRow(
    @SerialName("user_id") val userId: String,
    val name: String,
    val email: String,
    val age: Int? = null,
    @SerialName("stroke_type") val strokeType: String? = null,
    val condition: String? = null
)

@Serializable
private data class TherapistProfileRow(
    @SerialName("user_id") val userId: String,
    val name: String,
    @SerialName("clinic_name") val clinicName: String? = null,
    @SerialName("license_number") val licenseNumber: String? = null
)

class AuthRepository {

    private val client = supabase   // ✅ assign the value, no type annotation needed

    suspend fun signUp(email: String, password: String): Result<String> {
        return try {
            val result = client.auth.signUpWith(Email) {
                this.email = email
                this.password = password
            }
            val userId = result?.id ?: client.auth.currentUserOrNull()?.id
            if (userId != null) {
                Result.success(userId)
            } else {
                Result.failure(Exception("Sign up failed: no user ID returned"))
            }
        } catch (e: Exception) {
            if (e.message?.contains("already registered", ignoreCase = true) == true) {
                signIn(email, password)
            } else {
                Result.failure(Exception(e.message ?: "Registration failed"))
            }
        }
    }

    suspend fun signIn(email: String, password: String): Result<String> {
        return try {
            client.auth.signInWith(Email) {
                this.email = email
                this.password = password
            }
            val userId = client.auth.currentUserOrNull()?.id
            if (userId != null) {
                Result.success(userId)
            } else {
                Result.failure(Exception("Login failed: no user session found"))
            }
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Login failed"))
        }
    }

    suspend fun createUserProfile(
        userId: String,
        email: String,
        fullName: String,
        role: UserRole,
        age: Int? = null,
        strokeType: String? = null,
        condition: String? = null,
        clinicName: String? = null,
        licenseNumber: String? = null
    ): Result<Unit> {
        return try {
            val userRow = UserRow(
                id = userId,
                email = email,
                role = role.value
            )
            client.postgrest["users"].upsert(userRow) {
                onConflict = "id"
            }

            when (role) {
                UserRole.PATIENT -> {
                    val patientRow = PatientRow(
                        userId = userId,
                        name = fullName,
                        email = email,
                        age = age,
                        strokeType = strokeType,
                        condition = condition
                    )
                    client.postgrest["patients"].upsert(patientRow) {
                        onConflict = "user_id"
                    }
                }
                UserRole.THERAPIST -> {
                    val therapistRow = TherapistProfileRow(
                        userId = userId,
                        name = fullName,
                        clinicName = clinicName,
                        licenseNumber = licenseNumber
                    )
                    client.postgrest["therapist_profiles"].upsert(therapistRow) {
                        onConflict = "user_id"
                    }
                }
                UserRole.ADMIN -> {
                    // no profile row
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception("Profile setup failed: ${e.message ?: "Unknown error"}"))
        }
    }

    suspend fun getUserRole(userId: String): Result<String> {
        return try {
            val result = client.postgrest["users"]
                .select(columns = Columns.list("role")) {
                    filter { eq("id", userId) }
                }
                .decodeSingle<UserRow>()
            Result.success(result.role)
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Failed to fetch user role"))
        }
    }

    suspend fun signOut() {
        client.auth.signOut()
    }

    fun getCurrentUser() = client.auth.currentUserOrNull()
}