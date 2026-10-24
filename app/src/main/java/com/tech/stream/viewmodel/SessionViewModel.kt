package com.tech.stream.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tech.stream.data.model.SessionHistoryItem
import com.tech.stream.data.repository.PatientRepository
import com.tech.stream.data.supabase.AuthRepository
import com.tech.stream.data.supabase.SessionRepository
import com.tech.stream.util.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class SessionState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val recentSessions: List<SessionHistoryItem> = emptyList(),
    val error: String? = null
)

class SessionViewModel : ViewModel() {

    private val repository = SessionRepository()
    private val authRepository = AuthRepository()
    private val patientRepository = PatientRepository()

    private val _sessionState = MutableStateFlow(SessionState())
    val sessionState: StateFlow<SessionState> = _sessionState

    private var currentPatientId: String? = null

    fun setPatientId(patientId: String?) {
        currentPatientId = patientId
    }

    fun loadRecentSessions() {
        val userId = authRepository.getCurrentUser()?.id ?: return
        viewModelScope.launch {
            _sessionState.value = _sessionState.value.copy(isLoading = true)
            val patientId = currentPatientId
                ?: patientRepository.getPatientProfile(userId).getOrNull()?.id
                ?: run {
                    _sessionState.value = _sessionState.value.copy(
                        isLoading = false,
                        recentSessions = emptyList(),
                        error = "No patient profile found"
                    )
                    return@launch
                }
            currentPatientId = patientId

            repository.getRecentSessions(patientId = patientId, limit = 10).fold(
                onSuccess = { sessions ->
                    _sessionState.value = _sessionState.value.copy(
                        isLoading = false,
                        recentSessions = sessions
                    )
                },
                onFailure = { e ->
                    _sessionState.value = _sessionState.value.copy(
                        isLoading = false,
                        error = e.toUserMessage()
                    )
                }
            )
        }
    }

    /** "Try again" on the Progress screen: drop the old error, then the same load as before. */
    fun retryLoadRecentSessions() {
        _sessionState.value = _sessionState.value.copy(error = null)
        loadRecentSessions()
    }

    fun clearSavedState() {
        _sessionState.value = _sessionState.value.copy(isSaved = false, error = null)
    }
}
