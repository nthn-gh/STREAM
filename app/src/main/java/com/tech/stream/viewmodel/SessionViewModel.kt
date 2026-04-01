package com.tech.stream.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tech.stream.data.model.ExerciseSession
import com.tech.stream.data.supabase.AuthRepository
import com.tech.stream.data.supabase.SessionRepository      // ✅ correct package
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import com.tech.stream.data.model.UserRole


data class SessionState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val recentSessions: List<ExerciseSession> = emptyList(),
    val error: String? = null
)

class SessionViewModel : ViewModel() {

    private val repository = SessionRepository()
    private val authRepository = AuthRepository()

    private val _sessionState = MutableStateFlow(SessionState())
    val sessionState: StateFlow<SessionState> = _sessionState

    // ── Load recent sessions ───────────────────────────────────────────
    fun loadRecentSessions() {
        val userId = authRepository.getCurrentUser()?.id ?: return
        viewModelScope.launch {
            _sessionState.value = _sessionState.value.copy(isLoading = true)
            repository.getRecentSessions(userId = userId, limit = 10).fold(  // ✅ userId param
                onSuccess = { sessions ->
                    _sessionState.value = _sessionState.value.copy(
                        isLoading = false,
                        recentSessions = sessions
                    )
                },
                onFailure = { e ->
                    _sessionState.value = _sessionState.value.copy(
                        isLoading = false,
                        error = e.message
                    )
                }
            )
        }
    }

    // ── Save session after completion ──────────────────────────────────
    fun saveSession(
        exerciseName: String,
        repsCompleted: Int,
        targetReps: Int,
        durationSeconds: Int
    ) {
        val userId = authRepository.getCurrentUser()?.id ?: return
        val completionPercent = if (targetReps > 0)
            (repsCompleted.toDouble() / targetReps * 100).coerceAtMost(100.0)
        else 0.0
        val score = when {
            completionPercent >= 90 -> "Excellent"
            completionPercent >= 70 -> "Good"
            completionPercent >= 50 -> "Fair"
            else -> "Needs Work"
        }

        viewModelScope.launch {
            _sessionState.value = _sessionState.value.copy(isSaving = true, error = null)
            repository.saveSession(              // ✅ matches new SessionRepository signature
                userId = userId,
                exerciseName = exerciseName,
                repsCompleted = repsCompleted,
                targetReps = targetReps,
                durationSeconds = durationSeconds,
                completionPercent = completionPercent,
                score = score
            ).fold(
                onSuccess = {
                    _sessionState.value = _sessionState.value.copy(
                        isSaving = false,
                        isSaved = true
                    )
                    loadRecentSessions()
                },
                onFailure = { e ->
                    _sessionState.value = _sessionState.value.copy(
                        isSaving = false,
                        error = "Failed to save session: ${e.message}"
                    )
                }
            )
        }
    }

    fun clearSavedState() {
        _sessionState.value = _sessionState.value.copy(isSaved = false, error = null)
    }
}