package com.tech.stream.data.supabase

import com.tech.stream.data.model.UserRole
import com.tech.stream.data.serialization.StringOrEmptySerializer
import com.tech.stream.util.SafeLog
import com.tech.stream.util.UserFacingException
import com.tech.stream.util.isUserAlreadyExists
import com.tech.stream.util.toUserMessage
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UserRow(
    val id: String,
    val email: String,
    @Serializable(with = StringOrEmptySerializer::class)
    @SerialName("full_name") val fullName: String = "",
    val role: String
)

@Serializable
private data class PatientRow(
    @SerialName("user_id") val userId: String,
    val name: String,
    val email: String,
    @SerialName("therapist_id") val therapistId: String? = null,
    val age: Int? = null,
    @SerialName("stroke_type") val strokeType: String? = null,
    val condition: String? = null
)

@Serializable
private data class ClaimPatientRecordParams(
    @SerialName("p_email") val email: String,
    @SerialName("p_code") val code: String
)

@Serializable
private data class TherapistProfileRow(
    @SerialName("user_id") val userId: String,
    val name: String,
    @SerialName("clinic_name") val clinicName: String? = null,
    @SerialName("license_number") val licenseNumber: String? = null
)

data class AuthSessionState(
    val userId: String,
    val email: String?,
    val role: String,
    val fullName: String = "",
    val isEmailVerified: Boolean
)

class AuthRepository {

    private val client = supabase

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
                Result.failure(UserFacingException("Sign up didn't finish. Please try again."))
            }
        } catch (e: Exception) {
            if (e.isUserAlreadyExists()) {
                signIn(email, password).map { it.userId }
            } else {
                SafeLog.warn(TAG, "signUp failed", e)
                Result.failure(e)
            }
        }
    }

    suspend fun signIn(email: String, password: String): Result<AuthSessionState> {
        return try {
            client.auth.signInWith(Email) {
                this.email = email
                this.password = password
            }
            val session = restoreSession().getOrNull()
            if (session != null) {
                Result.success(session)
            } else {
                Result.failure(UserFacingException("Couldn't sign you in. Please try again."))
            }
        } catch (e: Exception) {
            SafeLog.warn(TAG, "signIn failed", e)
            Result.failure(e)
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
        licenseNumber: String? = null,
        inviteCode: String? = null
    ): Result<Unit> {
        return try {
            val userRow = UserRow(
                id = userId,
                email = email,
                fullName = fullName,
                role = role.value
            )
            client.postgrest["users"].upsert(userRow) {
                onConflict = "id"
            }

            when (role) {
                UserRole.PATIENT -> {
                    // claim_patient_record() is the only door for linking to a
                    // therapist-pre-created row -- it verifies email + claim_code
                    // together server-side (see 20260906_add_patient_claim_code.sql
                    // for why a raw RLS policy on claim_code wouldn't actually be
                    // secure here). A wrong/missing code returns null, same as no
                    // matching row existing at all -- falls through to creating a
                    // new, independent patient row exactly as before.
                    val claimedId = if (!inviteCode.isNullOrBlank()) {
                        client.postgrest.rpc(
                            "claim_patient_record",
                            ClaimPatientRecordParams(email = email, code = inviteCode)
                        ).decodeAsOrNull<String>()
                    } else {
                        null
                    }

                    if (claimedId == null) {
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
            SafeLog.warn(TAG, "createUserProfile failed", e)
            Result.failure(UserFacingException("Profile setup failed. ${e.toUserMessage()}", e))
        }
    }

    suspend fun getUser(userId: String): Result<UserRow> {
        return try {
            val result = client.postgrest["users"]
                .select(columns = Columns.list("id", "email", "full_name", "role")) {
                    filter { eq("id", userId) }
                }
                .decodeList<UserRow>()
                .firstOrNull()
                ?: return Result.failure(UserFacingException("We couldn't find your profile."))
            Result.success(result)
        } catch (e: Exception) {
            SafeLog.warn(TAG, "getUser failed", e)
            Result.failure(e)
        }
    }

    suspend fun getUserRole(userId: String): Result<String> = getUser(userId).map { it.role }

    /**
     * Restores the saved sign-in. [onProgress] (0-100) is told as each real step lands, for the startup
     * loader: 30 once the saved sign-in has been looked up, 85 once the profile request has come back.
     * Reaching 100 is the caller's job, when the whole restore is applied.
     */
    suspend fun restoreSession(onProgress: (Int) -> Unit = {}): Result<AuthSessionState?> {
        return try {
            val user = client.auth.currentUserOrNull() ?: return Result.success(null)
            onProgress(RESTORE_PROGRESS_SIGN_IN_FOUND)
            val profile = getUser(user.id).getOrNull()
            onProgress(RESTORE_PROGRESS_PROFILE_LOADED)
            Result.success(
                AuthSessionState(
                    userId = user.id,
                    email = user.email,
                    role = profile?.role ?: "patient",
                    fullName = profile?.fullName.orEmpty(),
                    isEmailVerified = user.emailConfirmedAt != null
                )
            )
        } catch (e: Exception) {
            SafeLog.warn(TAG, "restoreSession failed", e)
            Result.failure(e)
        }
    }

    suspend fun getCurrentUserEmail(): String? {
        return try {
            supabase.auth.currentSessionOrNull()?.user?.email
        } catch (e: Exception) {
            null
        }
    }

    suspend fun signOut() {
        client.auth.signOut()
    }

    fun getCurrentUser() = client.auth.currentUserOrNull()

    fun currentUserOrNull() = client.auth.currentUserOrNull()

    private companion object {
        const val TAG = "AuthRepository"
        const val RESTORE_PROGRESS_SIGN_IN_FOUND = 30
        const val RESTORE_PROGRESS_PROFILE_LOADED = 85
    }
}
