package com.tech.stream.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tech.stream.data.model.UserRole
import com.tech.stream.data.supabase.AuthRepository
import com.tech.stream.data.supabase.AuthSessionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isRestoring: Boolean = true,
    val isLoading: Boolean = false,
    val isLoggedIn: Boolean = false,
    val userRole: String? = null,
    val userEmail: String? = null,
    val userFullName: String? = null,
    val requiresEmailVerification: Boolean = false,
    val error: String? = null
)

data class RegisterUiState(
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false,
    val error: String? = null
)

class AuthViewModel : ViewModel() {

    private val authRepository = AuthRepository()

    private val _authState = MutableStateFlow(AuthUiState())
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _registerState = MutableStateFlow(RegisterUiState())
    val registerState: StateFlow<RegisterUiState> = _registerState.asStateFlow()

    private var pendingEmail = ""
    private var pendingPassword = ""
    private var pendingFullName = ""
    private var pendingRole = UserRole.PATIENT
    private var pendingAge: Int? = null
    private var pendingStrokeType: String? = null
    private var pendingCondition: String? = null
    private var pendingInviteCode: String? = null
    private var pendingClinicName: String? = null
    private var pendingLicenseNumber: String? = null

    init {
        restoreSession()
    }

    fun saveRegisterStep1(email: String, password: String, fullName: String) {
        pendingEmail = email
        pendingPassword = password
        pendingFullName = fullName
    }

    fun saveRegisterRole(role: UserRole) {
        pendingRole = role
    }

    fun savePatientFields(age: String, strokeType: String, condition: String, inviteCode: String = "") {
        pendingAge = age.toIntOrNull()
        pendingStrokeType = strokeType.ifBlank { null }
        pendingCondition = condition.ifBlank { null }
        pendingInviteCode = inviteCode.ifBlank { null }
    }

    fun saveTherapistFields(clinicName: String, licenseNumber: String) {
        pendingClinicName = clinicName.ifBlank { null }
        pendingLicenseNumber = licenseNumber.ifBlank { null }
    }

    fun completeRegistration() {
        if (_registerState.value.isLoading) return
        viewModelScope.launch {
            _registerState.value = RegisterUiState(isLoading = true)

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

            val profileResult = authRepository.createUserProfile(
                userId = userId,
                email = pendingEmail,
                fullName = pendingFullName,
                role = pendingRole,
                age = pendingAge,
                strokeType = pendingStrokeType,
                condition = pendingCondition,
                clinicName = pendingClinicName,
                licenseNumber = pendingLicenseNumber,
                inviteCode = pendingInviteCode
            )

            if (profileResult.isFailure) {
                _registerState.value = RegisterUiState(
                    error = profileResult.exceptionOrNull()?.message
                        ?.replace(Regex("https?://\\S+"), "")
                        ?: "Profile setup failed. Please try again."
                )
                return@launch
            }

            _authState.update {
                it.copy(
                    isRestoring = false,
                    isLoggedIn = false,
                    userEmail = pendingEmail,
                    userFullName = pendingFullName,
                    userRole = pendingRole.value,
                    requiresEmailVerification = true,
                    error = null
                )
            }
            _registerState.value = RegisterUiState(isSuccess = true)
        }
    }

    fun clearRegisterState() {
        _registerState.value = RegisterUiState()
    }

    fun signIn(email: String, password: String) {
        if (_authState.value.isLoading) return
        viewModelScope.launch {
            _authState.value = _authState.value.copy(
                isRestoring = false,
                isLoading = true,
                error = null
            )
            val result = authRepository.signIn(email, password)
            if (result.isFailure) {
                _authState.value = _authState.value.copy(
                    isLoading = false,
                    isRestoring = false,
                    error = result.exceptionOrNull()?.message
                        ?.replace(Regex("https?://\\S+"), "")
                        ?: "Login failed. Check your email and password."
                )
                return@launch
            }

            applySession(result.getOrNull()!!)
        }
    }

    fun restoreSession() {
        viewModelScope.launch {
            _authState.value = _authState.value.copy(isRestoring = true, error = null)
            val session = authRepository.restoreSession().getOrNull()
            if (session == null) {
                _authState.value = AuthUiState(isRestoring = false)
            } else {
                applySession(session)
            }
        }
    }

    fun checkVerificationStatus() {
        restoreSession()
    }

    fun clearError() {
        _authState.value = _authState.value.copy(error = null)
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            _authState.value = AuthUiState(isRestoring = false)
            _registerState.value = RegisterUiState()
        }
    }

    private fun applySession(session: AuthSessionState) {
        _authState.value = AuthUiState(
            isRestoring = false,
            isLoading = false,
            isLoggedIn = session.isEmailVerified,
            userRole = session.role,
            userEmail = session.email,
            userFullName = session.fullName,
            requiresEmailVerification = !session.isEmailVerified
        )
    }
}
