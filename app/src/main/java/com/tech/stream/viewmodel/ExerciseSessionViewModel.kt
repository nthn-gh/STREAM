package com.tech.stream.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import com.tech.stream.data.model.AssignedExercise
import com.tech.stream.data.model.AssignedExerciseSide
import com.tech.stream.data.model.assignedExerciseSide
import com.tech.stream.data.supabase.SessionRepository
import com.tech.stream.ml.AccuracyScorer
import com.tech.stream.ml.FeedbackEngine
import com.tech.stream.ml.RepCounter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExerciseSessionUiState(
    val isStarting: Boolean = false,
    val isPersisting: Boolean = false,
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val isCompleted: Boolean = false,
    val sessionId: String? = null,
    val patientId: String? = null,
    val planId: String = "",
    val planExerciseId: String = "",
    val exerciseId: String = "",
    val exerciseName: String = "",
    val assignedArm: RepCounter.ArmSide? = null,
    val therapistInstructions: String? = null,
    val targetSets: Int = 0,
    val targetReps: Int = 0,
    val durationSecondsTarget: Int = 0,
    val romMinDegrees: Double? = null,
    val romMaxDegrees: Double? = null,
    val repsCompleted: Int = 0,
    val elapsedSeconds: Int = 0,
    val currentAngle: Double = 0.0,
    val maxRangeOfMotion: Double = 0.0,
    val averageAccuracy: Double = 0.0,
    val feedbackText: String = "Position yourself in frame",
    val isCorrectForm: Boolean = true,
    val trackedArm: RepCounter.ArmSide? = null,
    val trackedHandIndex: Int? = null,
    val handDetected: Boolean = false,
    val extendedFingerCount: Int = 0,
    val error: String? = null
)

class ExerciseSessionViewModel : ViewModel() {

    private val sessionRepository = SessionRepository()
    private val accuracyScorer = AccuracyScorer()

    private val _uiState = MutableStateFlow(ExerciseSessionUiState())
    val uiState: StateFlow<ExerciseSessionUiState> = _uiState.asStateFlow()

    private var repCounter: RepCounter? = null
    private var feedbackEngine: FeedbackEngine? = null
    private var timerJob: Job? = null
    private var accuracySampleCount = 0

    fun startSession(
        context: Context,
        patientId: String,
        exercise: AssignedExercise
    ) {
        val currentState = _uiState.value
        if (currentState.isActive && currentState.planExerciseId == exercise.planExerciseId) return

        val assignedArm = exercise.assignedExerciseSide()?.toArmSide()

        feedbackEngine?.shutdown()
        feedbackEngine = FeedbackEngine(context)
        repCounter = RepCounter(
            exerciseType = resolveExerciseType(exercise),
            preferredArm = assignedArm
        )
        accuracySampleCount = 0

        viewModelScope.launch {
            _uiState.update {
                ExerciseSessionUiState(
                    isStarting = true,
                    patientId = patientId,
                    planId = exercise.planId,
                    planExerciseId = exercise.planExerciseId,
                    exerciseId = exercise.exerciseId,
                    exerciseName = exercise.exerciseName,
                    assignedArm = assignedArm,
                    therapistInstructions = exercise.specialInstructions?.trim()?.takeIf { it.isNotBlank() },
                    targetSets = exercise.sets,
                    targetReps = exercise.reps,
                    durationSecondsTarget = exercise.durationSeconds,
                    romMinDegrees = exercise.romMinDegrees,
                    romMaxDegrees = exercise.romMaxDegrees,
                    feedbackText = initialFeedbackFor(assignedArm)
                )
            }

            sessionRepository.startSession(
                patientId = patientId,
                planId = exercise.planId,
                exerciseId = exercise.exerciseId
            ).fold(
                onSuccess = { session ->
                    _uiState.update {
                        it.copy(
                            isStarting = false,
                            isActive = true,
                            isPaused = false,
                            sessionId = session.id,
                            feedbackText = initialFeedbackFor(it.assignedArm)
                        )
                    }
                    startTimer()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isStarting = false,
                            error = error.message ?: "Unable to start session"
                        )
                    }
                }
            )
        }
    }

    fun processLandmarks(
        poseLandmarks: List<NormalizedLandmark>,
        handResult: HandLandmarkerResult?
    ) {
        val state = _uiState.value
        if (!state.isActive || state.isPaused) return

        val result = repCounter?.processLandmarks(poseLandmarks, handResult) ?: return
        val accuracyResult = accuracyScorer.score(
            observedDegrees = result.angle.toDouble(),
            romMinDegrees = state.romMinDegrees,
            romMaxDegrees = state.romMaxDegrees
        )
        val feedback = feedbackEngine?.buildCue(result.feedback, accuracyResult)
            ?: result.feedback

        accuracySampleCount += 1
        val nextAverageAccuracy = if (accuracySampleCount <= 1) {
            accuracyResult.score
        } else {
            ((_uiState.value.averageAccuracy * (accuracySampleCount - 1)) + accuracyResult.score) /
                accuracySampleCount.toDouble()
        }

        _uiState.update {
            it.copy(
                repsCompleted = result.repCount,
                currentAngle = result.angle.toDouble(),
                maxRangeOfMotion = maxOf(it.maxRangeOfMotion, result.angle.toDouble()),
                averageAccuracy = nextAverageAccuracy,
                feedbackText = feedback,
                isCorrectForm = result.isCorrectForm,
                trackedArm = result.trackedArm,
                trackedHandIndex = result.trackedHandIndex,
                handDetected = result.handDetected,
                extendedFingerCount = result.extendedFingerCount
            )
        }

        feedbackEngine?.speak(feedback)
    }

    fun pauseSession() {
        val state = _uiState.value
        val sessionId = state.sessionId ?: return
        if (!state.isActive || state.isPaused) return

        timerJob?.cancel()
        _uiState.update { it.copy(isPaused = true) }
        viewModelScope.launch {
            sessionRepository.pauseSession(sessionId, state.elapsedSeconds)
        }
    }

    fun resumeSession() {
        val state = _uiState.value
        val sessionId = state.sessionId ?: return
        if (!state.isPaused) return

        _uiState.update { it.copy(isPaused = false) }
        startTimer()
        viewModelScope.launch {
            sessionRepository.resumeSession(sessionId, state.elapsedSeconds)
        }
    }

    fun completeSession(onComplete: (() -> Unit)? = null) {
        val state = _uiState.value
        val sessionId = state.sessionId ?: return

        timerJob?.cancel()
        feedbackEngine?.stopSpeaking()
        _uiState.update {
            it.copy(
                isPersisting = true,
                isActive = false,
                isPaused = true,
                error = null
            )
        }
        viewModelScope.launch {
            sessionRepository.completeSession(
                sessionId = sessionId,
                exerciseId = state.exerciseId,
                repsCompleted = state.repsCompleted,
                durationSeconds = state.elapsedSeconds,
                rangeOfMotion = state.maxRangeOfMotion.takeIf { it > 0.0 },
                accuracyScore = state.averageAccuracy,
                notes = state.feedbackText
            ).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isPersisting = false,
                            isActive = false,
                            isPaused = false,
                            isCompleted = true
                        )
                    }
                    onComplete?.invoke()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isPersisting = false,
                            isActive = true,
                            isPaused = true,
                            error = error.message ?: "Unable to save session"
                        )
                    }
                }
            )
        }
    }

    fun clearSession() {
        timerJob?.cancel()
        repCounter?.reset()
        feedbackEngine?.shutdown()
        feedbackEngine = null
        accuracySampleCount = 0
        _uiState.value = ExerciseSessionUiState()
    }

    fun setError(message: String?) {
        _uiState.update { it.copy(error = message) }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        feedbackEngine?.shutdown()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { current ->
                    if (!current.isActive || current.isPaused) current
                    else current.copy(elapsedSeconds = current.elapsedSeconds + 1)
                }
            }
        }
    }

    private fun resolveExerciseType(exercise: AssignedExercise): RepCounter.ExerciseType {
        val name = exercise.exerciseName.lowercase()
        val joints = exercise.targetJoints.joinToString(" ").lowercase()
        return when {
            "shoulder" in joints || "shoulder" in name -> RepCounter.ExerciseType.SHOULDER_FLEXION
            "wrist" in joints || "wrist" in name -> RepCounter.ExerciseType.WRIST_ROTATION
            "finger" in joints || "finger" in name ||
            "hand" in joints || "hand" in name -> RepCounter.ExerciseType.WRIST_ROTATION
            "elbow" in joints || "elbow" in name -> RepCounter.ExerciseType.ELBOW_FLEXION
            "knee" in joints || "knee" in name ||
            "leg" in joints || "leg" in name -> RepCounter.ExerciseType.ELBOW_FLEXION
            "ankle" in joints || "ankle" in name ||
            "foot" in joints || "foot" in name -> RepCounter.ExerciseType.ELBOW_FLEXION
            else -> {
                android.util.Log.w(
                    TAG,
                    "resolveExerciseType: no mapping for '${exercise.exerciseName}' " +
                        "joints='${exercise.targetJoints}'; defaulting to ELBOW_FLEXION"
                )
                RepCounter.ExerciseType.ELBOW_FLEXION
            }
        }
    }

    companion object {
        private const val TAG = "ExerciseSessionViewModel"
    }

    private fun initialFeedbackFor(assignedArm: RepCounter.ArmSide?): String {
        return assignedArm?.let { "Show your ${it.displayName()} arm and hand in frame" }
            ?: "Position yourself in frame"
    }
}

private fun AssignedExerciseSide.toArmSide(): RepCounter.ArmSide {
    return when (this) {
        AssignedExerciseSide.LEFT -> RepCounter.ArmSide.LEFT
        AssignedExerciseSide.RIGHT -> RepCounter.ArmSide.RIGHT
    }
}

private fun RepCounter.ArmSide.displayName(): String {
    return if (this == RepCounter.ArmSide.LEFT) "left" else "right"
}
