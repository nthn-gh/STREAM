package com.tech.stream.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tech.stream.data.model.UserRole
import com.tech.stream.data.supabase.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// ─── Registration State ─────────────────────────────────────────────────────
// Two distinct loading + error states: one per step.
// This lets RegisterScreen show "Creating account…" vs "Setting up profile…"
// and lets you debug exactly which DB call failed.
sealed class RegisterState {
    object Idle : RegisterState()
    object LoadingAuth : RegisterState()          // Step 1: auth.users
    object LoadingProfile : RegisterState()       // Step 2: public.users + role table
    object Success : RegisterState()
    data class AuthError(val message: String) : RegisterState()    // Step 1 failed
    data class ProfileError(val message: String) : RegisterState() // Step 2 failed
}

// ─── Login State ────────────────────────────────────────────────────────────
sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    data class Success(val userId: String, val role: String) : AuthState()
    data class Error(val message: String) : AuthState()
}

// ─── Form State ─────────────────────────────────────────────────────────────
data class RegisterFormState(
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val role: UserRole = UserRole.PATIENT,
    // Patient fields
    val age: Int? = null,
    val strokeType: String? = null,
    val condition: String? = null,
    // Therapist fields
    val clinicName: String? = null,
    val licenseNumber: String? = null
)

class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _registerState = MutableStateFlow<RegisterState>(RegisterState.Idle)
    val registerState: StateFlow<RegisterState> = _registerState.asStateFlow()

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _formState = MutableStateFlow(RegisterFormState())
    val formState: StateFlow<RegisterFormState> = _formState.asStateFlow()

    fun updateForm(update: RegisterFormState.() -> RegisterFormState) {
        _formState.value = _formState.value.update()
    }

    fun completeRegistration() {
        // Double-submit guard
        val current = _registerState.value
        if (current is RegisterState.LoadingAuth || current is RegisterState.LoadingProfile) return

        val form = _formState.value

        viewModelScope.launch {

            // ── Step 1: Create auth user ──────────────────────────────────────
            _registerState.value = RegisterState.LoadingAuth
            val authResult = authRepository.signUp(form.email, form.password)

            if (authResult.isFailure) {
                _registerState.value = RegisterState.AuthError(
                    authResult.exceptionOrNull()?.message
                        ?.replace(Regex("https?://\\S+"), "")
                        ?: "Registration failed. Please try again."
                )
                return@launch
            }

            val userId = authResult.getOrNull()!!

            // ── Step 2: Create profile rows ───────────────────────────────────
            _registerState.value = RegisterState.LoadingProfile
            val profileResult = authRepository.createUserProfile(
                userId = userId,
                email = form.email,
                fullName = form.fullName,
                role = form.role,
                age = form.age,
                strokeType = form.strokeType,
                condition = form.condition,
                clinicName = form.clinicName,
                licenseNumber = form.licenseNumber
            )

            if (profileResult.isFailure) {
                _registerState.value = RegisterState.ProfileError(
                    profileResult.exceptionOrNull()?.message
                        ?.replace(Regex("https?://\\S+"), "")
                        ?: "Profile setup failed. Please try again or contact support."
                )
                return@launch
            }

            _registerState.value = RegisterState.Success
        }
    }

    fun signIn(email: String, password: String) {
        if (_authState.value is AuthState.Loading) return

        viewModelScope.launch {
            _authState.value = AuthState.Loading
            val result = authRepository.signIn(email, password)

            if (result.isFailure) {
                _authState.value = AuthState.Error(
                    result.exceptionOrNull()?.message
                        ?.replace(Regex("https?://\\S+"), "")
                        ?: "Login failed. Check your email and password."
                )
                return@launch
            }

            val userId = result.getOrNull()!!
            val role = authRepository.getUserRole(userId).getOrNull() ?: "patient"
            _authState.value = AuthState.Success(userId, role)
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _authState.value = AuthState.Idle
            _registerState.value = RegisterState.Idle
        }
    }

    fun resetRegisterState() {
        _registerState.value = RegisterState.Idle
    }
}