package com.tech.stream.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tech.stream.data.model.AssignedExercise
import com.tech.stream.data.model.ExercisePlan
import com.tech.stream.data.model.PatientProfile
import com.tech.stream.data.model.ProgressMetric
import com.tech.stream.data.model.SessionHistoryItem
import com.tech.stream.data.repository.PatientAssignment
import com.tech.stream.data.repository.PatientRepository
import com.tech.stream.data.supabase.AuthRepository
import com.tech.stream.data.supabase.SessionRepository
import com.tech.stream.util.SafeLog
import com.tech.stream.util.toUserMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class PatientHomeState(
    val isLoading: Boolean = false,
    val profile: PatientProfile? = null,
    val activePlan: ExercisePlan? = null,
    val assignedExercises: List<AssignedExercise> = emptyList(),
    val completedExerciseIdsToday: Set<String> = emptySet(),
    val recentSessions: List<SessionHistoryItem> = emptyList(),
    val progressMetrics: List<ProgressMetric> = emptyList(),
    val therapist: PatientTherapistState = PatientTherapistState.Loading,
    val error: String? = null,
    val lastRefreshedAtEpochMillis: Long? = null
)

class PatientViewModel : ViewModel() {

    private val patientRepository = PatientRepository()
    private val authRepository = AuthRepository()
    private val sessionRepository = SessionRepository()

    private val _state = MutableStateFlow(PatientHomeState())
    val state: StateFlow<PatientHomeState> = _state
    private var loadJob: Job? = null

    init {
        loadPatientData()
    }

    fun loadPatientData(forceRefresh: Boolean = false) {
        val userId = authRepository.getCurrentUser()?.id ?: run {
            _state.value = _state.value.copy(
                isLoading = false,
                error = "No authenticated patient session"
            )
            return
        }
        if (loadJob?.isActive == true) return
        if (!forceRefresh && !shouldRefreshAssignments()) return

        loadJob = viewModelScope.launch {
            _state.value = _state.value.copy(
                isLoading = true,
                error = null,
                therapist = _state.value.therapist.unlessReady(PatientTherapistState.Loading)
            )

            val profileResult = patientRepository.getPatientProfile(userId)
            profileResult.fold(
                onSuccess = { profile ->
                    if (profile == null) {
                        _state.value = _state.value.copy(
                            isLoading = false,
                            profile = null,
                            activePlan = null,
                            assignedExercises = emptyList(),
                            recentSessions = emptyList(),
                            completedExerciseIdsToday = emptySet(),
                            therapist = PatientTherapistState.Unavailable,
                            error = "No patient profile found",
                            lastRefreshedAtEpochMillis = System.currentTimeMillis()
                        )
                        return@launch
                    }

                    val (assignmentResult, progressMetricsResult, recentSessionsResult, completedTodayResult, therapistResult) =
                        coroutineScope {
                            val assignmentDeferred = async { patientRepository.getPatientAssignment(profile.id) }
                            val progressDeferred = async { patientRepository.getProgressMetrics(profile.id) }
                            val recentSessionsDeferred = async {
                                sessionRepository.getRecentSessions(profile.id, limit = 5)
                            }
                            val completedTodayDeferred = async {
                                sessionRepository.getCompletedExerciseIdsToday(profile.id)
                            }
                            val hasTherapist = !profile.therapistId.isNullOrBlank()
                            val therapistDeferred = async {
                                if (hasTherapist) patientRepository.getMyTherapist()
                                else Result.success(null)
                            }

                            Quintuple(
                                assignmentDeferred.await(),
                                progressDeferred.await(),
                                recentSessionsDeferred.await(),
                                completedTodayDeferred.await(),
                                therapistDeferred.await()
                            )
                        }

                    val therapistState = resolveTherapistState(
                        hasTherapistAssigned = !profile.therapistId.isNullOrBlank(),
                        lookup = therapistResult
                    )
                    therapistResult.exceptionOrNull()?.let {
                        SafeLog.warn(TAG, "get_my_therapist failed", it)
                    }
                    if (therapistState is PatientTherapistState.Unavailable) {
                        Log.w(TAG, "Patient has a linked therapist but it could not be resolved")
                    }

                    val assignment = assignmentResult.getOrDefault(PatientAssignment())
                    val firstError = assignmentResult.exceptionOrNull()?.toAssignmentSyncMessage()
                        ?: progressMetricsResult.exceptionOrNull()?.toUserMessage()
                        ?: recentSessionsResult.exceptionOrNull()?.toUserMessage()
                        ?: completedTodayResult.exceptionOrNull()?.toUserMessage()

                    _state.value = _state.value.copy(
                        isLoading = false,
                        profile = profile,
                        activePlan = assignment.activePlan,
                        assignedExercises = assignment.assignedExercises,
                        recentSessions = recentSessionsResult.getOrDefault(emptyList()),
                        progressMetrics = progressMetricsResult.getOrDefault(emptyList()),
                        completedExerciseIdsToday = completedTodayResult.getOrDefault(emptySet()),
                        therapist = if (therapistResult.isFailure) {
                            _state.value.therapist.unlessReady(therapistState)
                        } else {
                            therapistState
                        },
                        error = firstError,
                        lastRefreshedAtEpochMillis = System.currentTimeMillis()
                    )
                },
                onFailure = { e ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        therapist = _state.value.therapist.unlessReady(PatientTherapistState.Unavailable),
                        error = e.toUserMessage(),
                        lastRefreshedAtEpochMillis = System.currentTimeMillis()
                    )
                }
            )
        }
    }

    fun getPatientId(): String? = _state.value.profile?.id

    // null = not known (profile not loaded, or no value): the screens show a dash, never a made-up 0.
    fun getTotalSessionsDisplay(): String? = _state.value.profile?.totalSessions?.toString()
    fun getStreakDisplay(): String? = _state.value.profile?.currentStreak?.toString()
    fun getDisplayName(): String =
        _state.value.profile?.fullName?.split(" ")?.firstOrNull() ?: "Patient"

    fun getAssignedExercises(): List<AssignedExercise> = _state.value.assignedExercises

    fun refreshAssignmentsIfNeeded(maxAgeMillis: Long = DEFAULT_ASSIGNMENT_STALE_MS) {
        if (shouldRefreshAssignments(maxAgeMillis)) {
            loadPatientData(forceRefresh = true)
        }
    }

    fun setRemindersEnabled(enabled: Boolean) =
        updateSetting("reminders_enabled", enabled) { it.copy(remindersEnabled = enabled) }

    fun setSessionSummariesEnabled(enabled: Boolean) =
        updateSetting("session_summaries_enabled", enabled) { it.copy(sessionSummariesEnabled = enabled) }

    fun setTherapistMessagesEnabled(enabled: Boolean) =
        updateSetting("therapist_messages_enabled", enabled) { it.copy(therapistMessagesEnabled = enabled) }

    fun setWeeklyReportsEnabled(enabled: Boolean) =
        updateSetting("weekly_reports_enabled", enabled) { it.copy(weeklyReportsEnabled = enabled) }

    fun setHapticFeedbackEnabled(enabled: Boolean) =
        updateSetting("haptic_feedback_enabled", enabled) { it.copy(hapticFeedbackEnabled = enabled) }

    fun setVoiceGuidanceEnabled(enabled: Boolean) =
        updateSetting("voice_guidance_enabled", enabled) { it.copy(voiceGuidanceEnabled = enabled) }

    fun setHighContrastEnabled(enabled: Boolean) =
        updateSetting("high_contrast_enabled", enabled) { it.copy(highContrastEnabled = enabled) }

    fun setLargeTextEnabled(enabled: Boolean) =
        updateSetting("large_text_enabled", enabled) { it.copy(largeTextEnabled = enabled) }

    private fun updateSetting(
        column: String,
        enabled: Boolean,
        applyLocally: (PatientProfile) -> PatientProfile
    ) {
        val previousProfile = _state.value.profile ?: return
        val patientId = previousProfile.id
        _state.value = _state.value.copy(profile = applyLocally(previousProfile), error = null)
        viewModelScope.launch {
            patientRepository.updatePatientSetting(patientId, column, enabled)
                .onFailure { e ->
                    _state.value = _state.value.copy(profile = previousProfile, error = e.toUserMessage())
                }
        }
    }

    private fun shouldRefreshAssignments(maxAgeMillis: Long = DEFAULT_ASSIGNMENT_STALE_MS): Boolean {
        val currentState = _state.value
        val lastRefreshedAt = currentState.lastRefreshedAtEpochMillis ?: return true
        val ageMillis = System.currentTimeMillis() - lastRefreshedAt
        return currentState.profile == null ||
            currentState.error != null ||
            currentState.activePlan == null ||
            currentState.assignedExercises.isEmpty() ||
            ageMillis >= maxAgeMillis
    }

    private data class Quintuple<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E
    )

    companion object {
        private const val DEFAULT_ASSIGNMENT_STALE_MS = 30_000L
        private const val TAG = "PatientViewModel"
    }
}

private fun Throwable.toAssignmentSyncMessage(): String {
    return "Unable to sync your assigned exercises. ${toUserMessage()}"
}
