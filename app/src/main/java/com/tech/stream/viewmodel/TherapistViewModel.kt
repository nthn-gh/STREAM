package com.tech.stream.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tech.stream.data.model.Alert
import com.tech.stream.data.model.PatientProfile
import com.tech.stream.data.model.TherapistProfile
import com.tech.stream.data.supabase.AuthRepository
import com.tech.stream.data.supabase.TherapistRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import com.tech.stream.data.model.ProgressMetric
import com.tech.stream.data.supabase.PatientSession
import com.tech.stream.data.model.UserRole


data class TherapistState(
    val isLoading: Boolean = false,
    val profile: TherapistProfile? = null,
    val patients: List<PatientProfile> = emptyList(),
    val alerts: List<Alert> = emptyList(),
    val error: String? = null
)

// ── Add to TherapistViewModel.kt ──────────────────────────────────

data class PatientDetailState(
    val isLoading: Boolean = false,
    val patient: PatientProfile? = null,
    val sessions: List<PatientSession> = emptyList(),
    val progressMetrics: List<ProgressMetric> = emptyList(),
    val error: String? = null
)

class TherapistViewModel : ViewModel() {

    private val _detailState = MutableStateFlow(PatientDetailState())
    val detailState: StateFlow<PatientDetailState> = _detailState

    fun loadPatientDetail(patientId: String) {
        viewModelScope.launch {
            _detailState.value = PatientDetailState(isLoading = true)

            launch {
                repository.getPatientById(patientId).fold(
                    onSuccess = { patient ->
                        _detailState.value = _detailState.value.copy(patient = patient)
                    },
                    onFailure = { e ->
                        _detailState.value = _detailState.value.copy(error = e.message)
                    }
                )
            }
            launch {
                repository.getPatientSessions(patientId).fold(
                    onSuccess = { sessions ->
                        _detailState.value = _detailState.value.copy(sessions = sessions)
                    },
                    onFailure = {}
                )
            }
            launch {
                repository.getPatientProgress(patientId).fold(
                    onSuccess = { metrics ->
                        _detailState.value = _detailState.value.copy(progressMetrics = metrics)
                    },
                    onFailure = {}
                )
            }
            _detailState.value = _detailState.value.copy(isLoading = false)
        }
    }

    fun addNote(patientId: String, note: String) {
        val therapistId = _state.value.profile?.id ?: return
        viewModelScope.launch {
            repository.addSessionNote(
                patientId = patientId,
                therapistId = therapistId,
                note = note
            )
        }
    }
    private val repository = TherapistRepository()
    private val authRepository = AuthRepository()

    private val _state = MutableStateFlow(TherapistState())
    val state: StateFlow<TherapistState> = _state

    init { loadDashboard() }

    fun loadDashboard() {
        val userId = authRepository.getCurrentUser()?.id ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, error = null)

            // Step 1 — Get therapist profile
            repository.getTherapistProfile(userId).fold(
                onSuccess = { profile ->
                    _state.value = _state.value.copy(profile = profile)
                    profile?.let { t ->
                        // Step 2 — Load patients + alerts in parallel
                        launch {
                            repository.getPatients(t.id).fold(
                                onSuccess = { patients ->
                                    _state.value = _state.value.copy(patients = patients)
                                },
                                onFailure = {}
                            )
                        }
                        launch {
                            repository.getAlerts(t.id).fold(
                                onSuccess = { alerts ->
                                    _state.value = _state.value.copy(alerts = alerts)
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

    fun resolveAlert(alertId: String) {
        viewModelScope.launch {
            repository.resolveAlert(alertId).fold(
                onSuccess = {
                    _state.value = _state.value.copy(
                        alerts = _state.value.alerts.filter { it.id != alertId }
                    )
                },
                onFailure = {}
            )
        }
    }



    fun getDisplayName() = _state.value.profile?.name?.split(" ")?.firstOrNull() ?: "Therapist"
    fun getPatientCount() = _state.value.patients.size
    fun getActiveAlertCount() = _state.value.alerts.size
    fun getHighPriorityAlerts() = _state.value.alerts.filter { it.priority == "high" }
    fun getActivePatients() = _state.value.patients.filter { it.status == "active" }
    fun getNeedsAttentionPatients() = _state.value.patients.filter { it.status == "needs_attention" }
}