package com.tech.stream.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tech.stream.data.model.UserRole
import com.tech.stream.data.supabase.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// ── Auth state (used by LoginScreen) ────────────────────────────────────
data class AuthUiState(
    val isLoading: Boolean = false,
    val isLoggedIn: Boolean = false,
    val userRole: String? = null,
    val userEmail: String? = null,
    val error: String? = null
)

// ── Register state (used by RegisterScreen) ──────────────────────────────
data class RegisterUiState(
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val error: String? = null
)

class AuthViewModel : ViewModel() {

    private val authRepository = AuthRepository()

    // ── Exposed states ───────────────────────────────────────────────────
    private val _authState = MutableStateFlow(AuthUiState())
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _registerState = MutableStateFlow(RegisterUiState())
    val registerState: StateFlow<RegisterUiState> = _registerState.asStateFlow()

    // ── Internal form fields (set by screens before calling completeRegistration) ──
    private var pendingEmail = ""
    private var pendingPassword = ""
    private var pendingFullName = ""
    private var pendingRole = UserRole.PATIENT
    private var pendingAge: Int? = null
    private var pendingStrokeType: String? = null
    private var pendingCondition: String? = null
    private var pendingClinicName: String? = null
    private var pendingLicenseNumber: String? = null

    // ── Form save helpers called by RegisterScreen ───────────────────────
    fun saveRegisterStep1(email: String, password: String, fullName: String) {
        pendingEmail = email
        pendingPassword = password
        pendingFullName = fullName
    }

    fun saveRegisterRole(role: UserRole) {
        pendingRole = role
    }

    fun savePatientFields(age: String, strokeType: String, condition: String) {
        pendingAge = age.toIntOrNull()
        pendingStrokeType = strokeType.ifBlank { null }
        pendingCondition = condition.ifBlank { null }
    }

    fun saveTherapistFields(clinicName: String, licenseNumber: String) {
        pendingClinicName = clinicName.ifBlank { null }
        pendingLicenseNumber = licenseNumber.ifBlank { null }
    }

    // ── Registration ─────────────────────────────────────────────────────
    fun completeRegistration() {
        if (_registerState.value.isLoading) return
        viewModelScope.launch {
            _registerState.value = RegisterUiState(isLoading = true)

            // Step 1 — create auth user
            val authResult = authRepository.signUp(pendingEmail, pendingPassword)
            if (authResult.isFailure) {
                _registerState.value = RegisterUiState(
                    error = authResult.exceptionOrNull()?.message
                        ?.replace(Regex("https?://\\S+"), "")
                        ?: "Registration failed. Please try again."
                )
                return@launch
            }

            val userId = authResult.getOrNull()!!

            // Step 2 — create profile rows
            val profileResult = authRepository.createUserProfile(
                userId = userId,
                email = pendingEmail,
                fullName = pendingFullName,
                role = pendingRole,
                age = pendingAge,
                strokeType = pendingStrokeType,
                condition = pendingCondition,
                clinicName = pendingClinicName,
                licenseNumber = pendingLicenseNumber
            )

            if (profileResult.isFailure) {
                _registerState.value = RegisterUiState(
                    error = profileResult.exceptionOrNull()?.message
                        ?.replace(Regex("https?://\\S+"), "")
                        ?: "Profile setup failed. Please try again."
                )
                return@launch
            }

            _registerState.value = RegisterUiState(isSuccess = true)
        }
    }

    fun clearRegisterState() {
        _registerState.value = RegisterUiState()
    }

    // ── Login ────────────────────────────────────────────────────────────
    fun signIn(email: String, password: String) {
        if (_authState.value.isLoading) return
        viewModelScope.launch {
            _authState.value = AuthUiState(isLoading = true)
            val result = authRepository.signIn(email, password)
            if (result.isFailure) {
                _authState.value = AuthUiState(
                    error = result.exceptionOrNull()?.message
                        ?.replace(Regex("https?://\\S+"), "")
                        ?: "Login failed. Check your email and password."
                )
                return@launch
            }

            val userId = result.getOrNull()!!
            val role = authRepository.getUserRole(userId).getOrNull() ?: "patient"
            _authState.value = AuthUiState(
                isLoggedIn = true,
                userRole = role,
                userEmail = email
            )
        }
    }

    fun clearError() {
        _authState.value = _authState.value.copy(error = null)
    }

    // ── Sign out ─────────────────────────────────────────────────────────
    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _authState.value = AuthUiState()
            _registerState.value = RegisterUiState()
        }
    }
}