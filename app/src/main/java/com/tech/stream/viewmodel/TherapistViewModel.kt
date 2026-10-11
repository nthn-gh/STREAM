package com.tech.stream.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tech.stream.data.model.Alert
import com.tech.stream.data.model.AssignedExercise
import com.tech.stream.data.model.Exercise
import com.tech.stream.data.model.ExercisePlan
import com.tech.stream.data.model.PatientProfile
import com.tech.stream.data.model.ProgressMetric
import com.tech.stream.data.model.SessionWithExercise
import com.tech.stream.data.model.TherapistProfile
import com.tech.stream.data.supabase.AuthRepository
import com.tech.stream.data.supabase.TherapistRepository
import com.tech.stream.util.toUserMessage
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch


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
    val activePlan: ExercisePlan? = null,
    val assignedExercises: List<AssignedExercise> = emptyList(),
    val availableExercises: List<Exercise> = emptyList(),
    val sessions: List<SessionWithExercise> = emptyList(),
    val progressMetrics: List<ProgressMetric> = emptyList(),
    val isAssigningExercise: Boolean = false,
    val assignmentMessage: String? = null,
    val error: String? = null
)

class TherapistViewModel : ViewModel() {
    private val repository = TherapistRepository()
    private val authRepository = AuthRepository()

    private val _detailState = MutableStateFlow(PatientDetailState())
    val detailState: StateFlow<PatientDetailState> = _detailState

    private val _state = MutableStateFlow(TherapistState())
    val state: StateFlow<TherapistState> = _state

    init { loadDashboard() }

    fun loadPatientDetail(patientId: String) {
        viewModelScope.launch {
            val therapistId = ensureTherapistId() ?: run {
                _detailState.value = PatientDetailState(
                    error = "Unable to load therapist profile"
                )
                return@launch
            }
            _detailState.value = PatientDetailState(isLoading = true)

            try {
                coroutineScope {
                    launch {
                        repository.getPatientById(patientId, therapistId).fold(
                            onSuccess = { patient ->
                                _detailState.value = _detailState.value.copy(patient = patient)
                            },
                            onFailure = { e ->
                                _detailState.value = _detailState.value.copy(error = e.toUserMessage())
                            }
                        )
                    }
                    launch {
                        repository.getPatientPlans(patientId, therapistId).fold(
                            onSuccess = { plans ->
                                _detailState.value = _detailState.value.copy(
                                    activePlan = plans.firstOrNull { it.status == "active" } ?: plans.firstOrNull()
                                )
                            },
                            onFailure = {}
                        )
                    }
                    launch {
                        repository.getAssignedExercises(patientId, therapistId).fold(
                            onSuccess = { assignedExercises ->
                                _detailState.value = _detailState.value.copy(assignedExercises = assignedExercises)
                            },
                            onFailure = {}
                        )
                    }
                    launch {
                        repository.getAvailableExercises().fold(
                            onSuccess = { exercises ->
                                _detailState.value = _detailState.value.copy(availableExercises = exercises)
                            },
                            onFailure = {}
                        )
                    }
                    launch {
                        repository.getPatientSessions(patientId, therapistId).fold(
                            onSuccess = { sessions ->
                                _detailState.value = _detailState.value.copy(sessions = sessions)
                            },
                            onFailure = {}
                        )
                    }
                    launch {
                        repository.getPatientProgress(patientId, therapistId).fold(
                            onSuccess = { metrics ->
                                _detailState.value = _detailState.value.copy(progressMetrics = metrics)
                            },
                            onFailure = {}
                        )
                    }
                }
            } finally {
                _detailState.value = _detailState.value.copy(isLoading = false)
            }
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

    fun assignExerciseToPatient(
        patientId: String,
        exerciseId: String,
        sets: Int,
        reps: Int,
        durationMinutes: Int,
        difficulty: String,
        specialInstructions: String?
    ) {
        val therapistId = _state.value.profile?.id ?: return
        viewModelScope.launch {
            _detailState.value = _detailState.value.copy(
                isAssigningExercise = true,
                assignmentMessage = null,
                error = null
            )
            repository.assignExerciseToPatient(
                patientId = patientId,
                therapistId = therapistId,
                exerciseId = exerciseId,
                sets = sets,
                reps = reps,
                durationMinutes = durationMinutes,
                difficulty = difficulty,
                specialInstructions = specialInstructions
            ).fold(
                onSuccess = {
                    _detailState.value = _detailState.value.copy(
                        isAssigningExercise = false,
                        assignmentMessage = "Exercise assigned successfully."
                    )
                    loadPatientDetail(patientId)
                    loadDashboard()
                },
                onFailure = { e ->
                    _detailState.value = _detailState.value.copy(
                        isAssigningExercise = false,
                        error = e.toUserMessage()
                    )
                }
            )
        }
    }

    fun clearAssignmentMessage() {
        _detailState.value = _detailState.value.copy(assignmentMessage = null)
    }

    private suspend fun ensureTherapistId(): String? {
        _state.value.profile?.id?.let { return it }
        val userId = authRepository.getCurrentUser()?.id ?: return null
        val profile = repository.getTherapistProfile(userId).getOrNull() ?: return null
        _state.value = _state.value.copy(profile = profile)
        return profile.id
    }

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
                        error = e.toUserMessage()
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
