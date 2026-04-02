package com.tech.stream.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tech.stream.data.model.ExercisePlan
import com.tech.stream.data.model.PatientProfile
import com.tech.stream.data.model.ProgressMetric
import com.tech.stream.data.supabase.AuthRepository
import com.tech.stream.data.repository.PatientRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import com.tech.stream.data.model.UserRole


data class PatientHomeState(
    val isLoading: Boolean = false,
    val profile: PatientProfile? = null,
    val activePlan: ExercisePlan? = null,
    val progressMetrics: List<ProgressMetric> = emptyList(),
    val error: String? = null
)

class PatientViewModel : ViewModel() {

    private val patientRepository = PatientRepository()
    private val authRepository = AuthRepository()

    private val _state = MutableStateFlow(PatientHomeState())
    val state: StateFlow<PatientHomeState> = _state

    init {
        loadPatientData()
    }

    fun loadPatientData() {
        val userId = authRepository.getCurrentUser()?.id ?: return

        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)

            // ── Fetch patient profile ──────────────────────────
            val profileResult = patientRepository.getPatientProfile(userId)
            profileResult.fold(
                onSuccess = { profile ->
                    _state.value = _state.value.copy(profile = profile)

                    // ── Fetch plan + metrics using patient ID ──
                    profile?.let { p ->
                        launch {
                            patientRepository.getActiveExercisePlan(p.id).fold(
                                onSuccess = { plan ->
                                    _state.value = _state.value.copy(activePlan = plan)
                                },
                                onFailure = {}
                            )
                        }
                        launch {
                            patientRepository.getProgressMetrics(p.id).fold(
                                onSuccess = { metrics ->
                                    _state.value = _state.value.copy(
                                        progressMetrics = metrics
                                    )
                                },
                                onFailure = {}
                            )
                        }
                    }
                    _state.value = _state.value.copy(isLoading = false)
                },
                onFailure = { e ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = e.message
                    )
                }
            )
        }
    }

    // ── Derived stats ──────────────────────────────────────────────────
    fun getAdherenceDisplay(): String {
        val rate = _state.value.profile?.adherenceRate ?: 0
        return "$rate%"
    }

    fun getTotalSessionsDisplay(): String {
        return "${_state.value.profile?.totalSessions ?: 0}"
    }

    fun getStreakDisplay(): String {
        return "${_state.value.profile?.currentStreak ?: 0}"
    }

    fun getDisplayName(): String {
        return _state.value.profile?.name?.split(" ")?.firstOrNull() ?: "Patient"
    }
}