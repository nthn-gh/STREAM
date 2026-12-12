package com.tech.stream.viewmodel

import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import com.tech.stream.data.model.AssignedExercise
import com.tech.stream.data.model.AssignedExerciseSide
import com.tech.stream.data.model.assignedExerciseSide
import com.tech.stream.data.supabase.SessionRepository
import com.tech.stream.debug.StreamCal
import com.tech.stream.ml.AccuracyScorer
import com.tech.stream.ml.BaselineCalibrator
import com.tech.stream.ml.FeedbackEngine
import com.tech.stream.ml.RepCounter
import com.tech.stream.ml.SessionReplayRecorder
import com.tech.stream.media.SessionVideoRecorder
import com.tech.stream.util.toUserMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CalibrationPhase { NONE, COUNTDOWN, CAPTURING, FAILED, DONE }

internal fun sessionSavedState(state: ExerciseSessionUiState, replayFailed: Boolean, videoFailed: Boolean = false): ExerciseSessionUiState =
    state.copy(
        isPersisting = false,
        isActive = false,
        isPaused = false,
        isCompleted = !replayFailed && !videoFailed,
        replaySaveFailed = replayFailed,
        videoSaveFailed = videoFailed
    )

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
    /** Public URL of the demo GIF for this exercise; null = none (the session shows no demo). */
    val demoUrl: String? = null,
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
    val isTrackingSupported: Boolean = true,
    val feedbackText: String = "Position yourself in frame",
    val isCorrectForm: Boolean = true,
    val trackedArm: RepCounter.ArmSide? = null,
    val trackedHandIndex: Int? = null,
    val handDetected: Boolean = false,
    val extendedFingerCount: Int = 0,
    val calibrationPhase: CalibrationPhase = CalibrationPhase.NONE,
    val calibrationCountdown: Int = 0,
    val calibrationProgress: Float = 0f,
    val calibrationFailure: String? = null,
    val calibrationFailedAttempts: Int = 0,
    /** True when the patient explicitly chose the standard (fixed) thresholds after failed calibration. */
    val isUncalibrated: Boolean = false,
    val replayOptedIn: Boolean = false,
    val replaySaveFailed: Boolean = false,
    val videoOptedIn: Boolean = false,
    val videoUnsupported: Boolean = false,
    val videoSaveFailed: Boolean = false,
    val error: String? = null
) {
    val isCalibrating: Boolean
        get() = calibrationPhase == CalibrationPhase.COUNTDOWN ||
            calibrationPhase == CalibrationPhase.CAPTURING ||
            calibrationPhase == CalibrationPhase.FAILED

    val canUseStandardThresholds: Boolean
        get() = calibrationPhase == CalibrationPhase.FAILED &&
            calibrationFailedAttempts >= ExerciseSessionViewModel.MAX_CALIBRATION_ATTEMPTS
}

class ExerciseSessionViewModel : ViewModel() {

    private val sessionRepository = SessionRepository()
    private val accuracyScorer = AccuracyScorer()
    private val replayRecorder = SessionReplayRecorder()
    private var videoRecorder: SessionVideoRecorder? = null

    private val _uiState = MutableStateFlow(ExerciseSessionUiState())
    val uiState: StateFlow<ExerciseSessionUiState> = _uiState.asStateFlow()

    private var repCounter: RepCounter? = null
    private var feedbackEngine: FeedbackEngine? = null
    private var timerJob: Job? = null
    private var calibrationJob: Job? = null
    private var calibrator: BaselineCalibrator? = null
    private val calibrationLock = Any()
    private var accuracySampleCount = 0
    private var failedRuleFormReps = 0
    private var unobservedRuleFormReps = 0

    fun startSession(
        context: Context,
        patientId: String,
        exercise: AssignedExercise,
        replayOptedIn: Boolean = false,
        videoOptedIn: Boolean = false
    ) {
        val currentState = _uiState.value
        if (currentState.isActive && currentState.planExerciseId == exercise.planExerciseId) return

        val assignedArm = exercise.assignedExerciseSide()?.toArmSide()
        val exerciseType = resolveExerciseType(exercise)
        val trackingSupported = exerciseType != null

        feedbackEngine?.shutdown()
        feedbackEngine = FeedbackEngine(context)
        repCounter = exerciseType?.let { type ->
            RepCounter(
                exerciseType = type,
                preferredArm = assignedArm,
                romMinDegrees = exercise.romMinDegrees
            )
        }
        calibrationJob?.cancel()
        calibrator = null
        accuracySampleCount = 0
        failedRuleFormReps = 0
        unobservedRuleFormReps = 0
        replayRecorder.reset()
        if (replayOptedIn) replayRecorder.optIn()
        videoRecorder?.discard()
        videoRecorder = null
        StreamCal.onSessionStart(context, exerciseType, assignedArm, exercise.romMinDegrees)

        viewModelScope.launch {
            _uiState.update {
                ExerciseSessionUiState(
                    isStarting = true,
                    patientId = patientId,
                    planId = exercise.planId,
                    planExerciseId = exercise.planExerciseId,
                    exerciseId = exercise.exerciseId,
                    exerciseName = exercise.exerciseName,
                    demoUrl = exercise.demoUrl?.trim()?.takeIf { it.isNotBlank() },
                    assignedArm = assignedArm,
                    therapistInstructions = exercise.specialInstructions?.trim()?.takeIf { it.isNotBlank() },
                    targetSets = exercise.sets,
                    targetReps = exercise.reps,
                    durationSecondsTarget = exercise.durationSeconds,
                    romMinDegrees = exercise.romMinDegrees,
                    romMaxDegrees = exercise.romMaxDegrees,
                    isTrackingSupported = trackingSupported,
                    replayOptedIn = replayOptedIn,
                    videoOptedIn = videoOptedIn,
                    feedbackText = if (trackingSupported) {
                        initialFeedbackFor(assignedArm)
                    } else {
                        "This exercise isn't tracked automatically yet — follow the instructions " +
                            "below and log your reps at your own pace."
                    }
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
                            feedbackText = if (it.isTrackingSupported) {
                                initialFeedbackFor(it.assignedArm)
                            } else {
                                it.feedbackText
                            }
                        )
                    }
                    startVideoIfReady()
                    if (_uiState.value.isTrackingSupported) {
                        // Frames must flow for calibration, so the session is active, but the
                        // timer and rep counting wait until the baseline is captured.
                        startCalibration()
                    } else {
                        startTimer()
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isStarting = false,
                            error = error.toUserMessage()
                        )
                    }
                }
            )
        }
    }

    fun processLandmarks(
        poseLandmarks: List<NormalizedLandmark>,
        handResult: HandLandmarkerResult?,
        timestampMs: Long
    ) {
        val state = _uiState.value
        if (!state.isActive || state.isPaused) return

        when (state.calibrationPhase) {
            CalibrationPhase.COUNTDOWN, CalibrationPhase.FAILED -> return
            CalibrationPhase.CAPTURING -> {
                observeCalibrationFrame(poseLandmarks, handResult)
                return
            }
            CalibrationPhase.NONE, CalibrationPhase.DONE -> Unit
        }

        val result = repCounter?.processLandmarks(poseLandmarks, handResult, timestampMs) ?: return
        if (result.repCompleted) {
            when (result.completedRepRuleForm) {
                false -> failedRuleFormReps++
                null -> unobservedRuleFormReps++
                true -> Unit
            }
        }

        // ROM is "degrees moved from the start position", scored once per completed rep at the
        // peak excursion reached. Scoring every frame would grade the resting pose as a miss.
        val accuracyResult = if (result.repCompleted) {
            accuracyScorer.score(
                excursionDegrees = result.completedRepPeakExcursion.toDouble(),
                romMinDegrees = state.romMinDegrees,
                romMaxDegrees = state.romMaxDegrees
            )
        } else {
            null
        }
        val feedback = if (accuracyResult != null) {
            feedbackEngine?.buildCue(result.feedback, accuracyResult) ?: result.feedback
        } else {
            result.feedback
        }

        var nextAverageAccuracy = _uiState.value.averageAccuracy
        if (accuracyResult != null) {
            accuracySampleCount += 1
            nextAverageAccuracy = if (accuracySampleCount <= 1) {
                accuracyResult.score
            } else {
                ((nextAverageAccuracy * (accuracySampleCount - 1)) + accuracyResult.score) /
                    accuracySampleCount.toDouble()
            }
        }

        _uiState.update {
            it.copy(
                repsCompleted = result.repCount,
                currentAngle = result.angle.toDouble(),
                maxRangeOfMotion = maxOf(it.maxRangeOfMotion, result.excursion.toDouble()),
                averageAccuracy = nextAverageAccuracy,
                feedbackText = feedback,
                isCorrectForm = result.isCorrectForm,
                trackedArm = result.trackedArm,
                trackedHandIndex = result.trackedHandIndex,
                handDetected = result.handDetected,
                extendedFingerCount = result.extendedFingerCount
            )
        }
        repCounter?.let { StreamCal.onRepFrame(result, it) } // after the rep count reaches UI state

        feedbackEngine?.speak(feedback)
    }

    fun setReplayConsent(optedIn: Boolean) {
        val state = _uiState.value
        if (!state.isActive || state.isPersisting || state.isCompleted) return
        if (optedIn) {
            replayRecorder.optIn()
            if (state.isPaused) replayRecorder.pause()
        } else {
            replayRecorder.decline()
        }
        _uiState.update { it.copy(replayOptedIn = optedIn) }
    }

    /** Called only with a successful pose result; no camera frame or other landmarks are retained. */
    fun recordPoseSample(poseLandmarks: List<NormalizedLandmark>, timestampMs: Long) {
        val state = _uiState.value
        if (state.isActive && !state.isPaused && !state.isPersisting && state.replayOptedIn &&
            (state.calibrationPhase == CalibrationPhase.DONE || !state.isTrackingSupported)) {
            replayRecorder.record(poseLandmarks, timestampMs)
        }
    }

    fun disposeReplayCapture() = replayRecorder.dispose()

    /** CameraX only supplies this recorder after Preview + Analysis + VideoCapture bind together. */
    fun attachVideoRecorder(recorder: SessionVideoRecorder?) {
        val state = _uiState.value
        if (!state.videoOptedIn) return
        if (recorder == null) {
            videoRecorder?.discard()
            videoRecorder = null
            _uiState.update { it.copy(videoOptedIn = false, videoUnsupported = true) }
            return
        }
        videoRecorder = recorder
        startVideoIfReady()
    }

    private fun startVideoIfReady() {
        if (!_uiState.value.isActive || !_uiState.value.videoOptedIn) return
        val recorder = videoRecorder ?: return
        try {
            recorder.start()
        } catch (_: Exception) {
            recorder.discard()
            videoRecorder = null
            _uiState.update { it.copy(videoOptedIn = false, videoUnsupported = true) }
        }
    }

    fun disposeVideoCapture() {
        videoRecorder?.discard()
        videoRecorder = null
    }

    fun continueAfterReplayFailure() {
        if (_uiState.value.replaySaveFailed || _uiState.value.videoSaveFailed) {
            _uiState.update { it.copy(replaySaveFailed = false, videoSaveFailed = false, isCompleted = true) }
        }
    }

    // ---- Baseline calibration -------------------------------------------------------------

    private fun startCalibration() {
        calibrationJob?.cancel()
        val newCalibrator = BaselineCalibrator()
        calibrator = newCalibrator
        StreamCal.onAttemptStart()
        _uiState.update {
            it.copy(
                calibrationPhase = CalibrationPhase.COUNTDOWN,
                calibrationCountdown = COUNTDOWN_SECONDS,
                calibrationProgress = 0f,
                calibrationFailure = null,
                feedbackText = "Get into your starting position"
            )
        }
        calibrationJob = viewModelScope.launch {
            for (second in COUNTDOWN_SECONDS downTo 1) {
                _uiState.update { it.copy(calibrationCountdown = second) }
                delay(1000L)
            }
            synchronized(calibrationLock) {
                newCalibrator.begin(SystemClock.uptimeMillis())
                StreamCal.onCaptureBegin(newCalibrator, SystemClock.uptimeMillis())
                _uiState.update {
                    it.copy(
                        calibrationPhase = CalibrationPhase.CAPTURING,
                        calibrationProgress = 0f,
                        feedbackText = "Hold still..."
                    )
                }
            }
            // Frame callbacks drive success; this tick makes the timeout fire even when no
            // frames arrive (arm out of frame) and keeps the progress ring moving.
            while (_uiState.value.calibrationPhase == CalibrationPhase.CAPTURING) {
                delay(TICK_MS)
                handleCalibrationStatus(newCalibrator, newCalibrator.onTick(SystemClock.uptimeMillis()))
            }
        }
    }

    private fun observeCalibrationFrame(
        poseLandmarks: List<NormalizedLandmark>,
        handResult: HandLandmarkerResult?
    ) {
        val activeCalibrator = calibrator ?: return
        val counter = repCounter ?: return
        val now = SystemClock.uptimeMillis()
        val observation = counter.observeForCalibration(poseLandmarks, handResult, now)
        StreamCal.onCalibrationFrame(poseLandmarks, handResult, observation, counter)
        val status = when (observation) {
            is RepCounter.CalibrationObservation.Valid -> activeCalibrator.onValid(observation.sample)
            is RepCounter.CalibrationObservation.Invalid -> activeCalibrator.onInvalid(now, observation.reason)
        }
        handleCalibrationStatus(activeCalibrator, status)
    }

    private fun handleCalibrationStatus(source: BaselineCalibrator, status: BaselineCalibrator.Status) {
        synchronized(calibrationLock) {
            // Ignore results from a superseded attempt or one that already finished.
            if (source !== calibrator || _uiState.value.calibrationPhase != CalibrationPhase.CAPTURING) return
            when (status) {
                is BaselineCalibrator.Status.Collecting ->
                    _uiState.update { it.copy(calibrationProgress = source.progress()) }
                is BaselineCalibrator.Status.TimedOut -> {
                    StreamCal.onAttemptTimedOut(status.reason)
                    failCalibration(timeoutMessage(status.reason))
                }
                is BaselineCalibrator.Status.Done -> acceptMeasurement(status.measurement)
            }
        }
    }

    private fun acceptMeasurement(measurement: BaselineCalibrator.Measurement) {
        val counter = repCounter ?: return
        val side = counter.activeArm ?: _uiState.value.assignedArm ?: RepCounter.ArmSide.LEFT
        val rejection = counter.setBaseline(
            RepCounter.Baseline(
                angle = measurement.angle,
                elbowAngle = measurement.elbowAngle,
                elbowHipOffset = measurement.elbowHipOffset,
                torsoLength = measurement.torsoLength,
                side = side
            )
        )
        if (rejection != null) {
            StreamCal.onAttemptRejected(rejection.message, measurement)
            failCalibration(rejection.message)
            return
        }
        StreamCal.onAttemptDone(measurement, counter.currentThresholds())
        android.util.Log.d(
            TAG,
            "Calibrated: baseline=${measurement.angle} stdev=${measurement.angleStdev} " +
                "samples=${measurement.sampleCount} thresholds=${counter.currentThresholds()}"
        )
        _uiState.update {
            it.copy(
                calibrationPhase = CalibrationPhase.DONE,
                calibrationProgress = 1f,
                calibrationFailure = null,
                feedbackText = initialFeedbackFor(it.assignedArm)
            )
        }
        startTimer()
    }

    private fun failCalibration(message: String) {
        _uiState.update {
            it.copy(
                calibrationPhase = CalibrationPhase.FAILED,
                calibrationFailure = message,
                calibrationFailedAttempts = it.calibrationFailedAttempts + 1,
                feedbackText = message
            )
        }
    }

    private fun timeoutMessage(reason: BaselineCalibrator.FailureReason): String = calibrationFailureMessage(reason)

    fun retryCalibration() {
        if (_uiState.value.calibrationPhase != CalibrationPhase.FAILED) return
        startCalibration()
    }

    /**
     * Explicit, user-chosen fallback after repeated failed calibration: counts reps with the
     * legacy fixed thresholds and marks the session uncalibrated in the UI.
     */
    fun continueWithStandardThresholds() {
        if (!_uiState.value.canUseStandardThresholds) return
        synchronized(calibrationLock) {
            calibrationJob?.cancel()
            calibrator = null
            repCounter?.clearBaseline()
            StreamCal.onFallbackChosen(_uiState.value.calibrationFailedAttempts)
            _uiState.update {
                it.copy(
                    calibrationPhase = CalibrationPhase.DONE,
                    calibrationFailure = null,
                    isUncalibrated = true,
                    feedbackText = initialFeedbackFor(it.assignedArm)
                )
            }
        }
        startTimer()
    }

    fun pauseSession() {
        val state = _uiState.value
        val sessionId = state.sessionId ?: return
        if (!state.isActive || state.isPaused || state.isCalibrating) return

        timerJob?.cancel()
        replayRecorder.pause()
        videoRecorder?.pause()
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
        replayRecorder.resume()
        videoRecorder?.resume()
        startTimer()
        viewModelScope.launch {
            sessionRepository.resumeSession(sessionId, state.elapsedSeconds)
        }
    }

    fun completeSession(onComplete: (() -> Unit)? = null) {
        val state = _uiState.value
        val sessionId = state.sessionId ?: return
        if (state.isPersisting || state.isCompleted || state.replaySaveFailed || state.videoSaveFailed) return

        timerJob?.cancel()
        calibrationJob?.cancel()
        replayRecorder.pause()
        videoRecorder?.stop()
        val replay = if (state.replayOptedIn) replayRecorder.snapshot() else null
        StreamCal.onSessionEnd()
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
            val validation = sessionValidation(
                tracked = state.isTrackingSupported,
                repsCompleted = state.repsCompleted,
                hasRomTarget = state.romMinDegrees?.let { it > 0.0 } == true,
                calibrated = repCounter?.isCalibrated == true && !state.isUncalibrated,
                failedRuleFormReps = failedRuleFormReps,
                unobservedRuleFormReps = unobservedRuleFormReps
            )
            val outcome = saveSessionMedia(
                saveResults = { sessionRepository.completeSession(
                    sessionId = sessionId,
                    exerciseId = state.exerciseId,
                    repsCompleted = state.repsCompleted,
                    durationSeconds = state.elapsedSeconds,
                    rangeOfMotion = state.maxRangeOfMotion.takeIf { it > 0.0 },
                    accuracyScore = state.averageAccuracy,
                    notes = state.feedbackText,
                    validationStatus = validation.status,
                    validationReason = validation.reason
                ) },
                saveReplay = if (state.replayOptedIn) { {
                    if (replay == null) Result.failure(IllegalStateException())
                    else sessionRepository.saveReplay(sessionId, replay)
                } } else null,
                saveVideo = if (state.videoOptedIn) { {
                    val videoFile = videoRecorder?.stopAndAwait()
                    val prepared = videoFile?.let { videoRecorder?.prepareForUpload(it) }
                    if (prepared == null || state.patientId == null) {
                        Result.failure(IllegalStateException())
                    } else sessionRepository.saveVideo(sessionId, state.patientId, prepared)
                } } else null
            )
            when (outcome) {
                is SessionMediaSaveResult.Saved -> {
                    replayRecorder.dispose()
                    disposeVideoCapture()
                    _uiState.update { sessionSavedState(it, outcome.replayFailed, outcome.videoFailed) }
                    if (!outcome.replayFailed && !outcome.videoFailed) onComplete?.invoke()
                }
                is SessionMediaSaveResult.ResultsFailed -> {
                    _uiState.update {
                        it.copy(
                            isPersisting = false,
                            isActive = true,
                            isPaused = true,
                            error = outcome.error.toUserMessage()
                        )
                    }
                }
            }
        }
    }

    fun clearSession() {
        timerJob?.cancel()
        StreamCal.onSessionEnd()
        calibrationJob?.cancel()
        calibrator = null
        repCounter?.reset()
        feedbackEngine?.shutdown()
        feedbackEngine = null
        accuracySampleCount = 0
        failedRuleFormReps = 0
        unobservedRuleFormReps = 0
        replayRecorder.reset()
        disposeVideoCapture()
        _uiState.value = ExerciseSessionUiState()
    }

    fun setError(message: String?) {
        _uiState.update { it.copy(error = message) }
    }

    override fun onCleared() {
        super.onCleared()
        StreamCal.onSessionEnd()
        timerJob?.cancel()
        calibrationJob?.cancel()
        feedbackEngine?.shutdown()
        replayRecorder.dispose()
        disposeVideoCapture()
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

    /**
     * Resolves which angle-based tracking (if any) applies to [exercise]. Returns
     * null -- not a default -- when nothing in RepCounter's pipeline can actually
     * measure this exercise, so the UI can show an honest "not tracked" state
     * instead of a plausible-looking but wrong score.
     *
     * target_joints (structured, therapist/catalog data) is the primary signal.
     * Name-substring matching only runs as a fallback for legacy rows that
     * somehow still have no target_joints -- it is not the primary path.
     */
    private fun resolveExerciseType(exercise: AssignedExercise): RepCounter.ExerciseType? {
        if (exercise.category.equals("balance", ignoreCase = true)) {
            // Balance/postural exercises aren't a joint-angle measurement at all --
            // routed here explicitly rather than through the joint map below.
            return null
        }

        if (exercise.targetJoints.isNotEmpty()) {
            return exercise.targetJoints
                .asSequence()
                .map { it.lowercase() }
                .firstNotNullOfOrNull { JOINT_TO_EXERCISE_TYPE[it] }
        }

        val type = resolveExerciseTypeByNameFallback(exercise.exerciseName)
        if (type == null) {
            android.util.Log.w(
                TAG,
                "resolveExerciseType: '${exercise.exerciseName}' has no target_joints and no " +
                    "name-fallback match; marking as not tracked rather than defaulting"
            )
        }
        return type
    }

    private fun resolveExerciseTypeByNameFallback(exerciseName: String): RepCounter.ExerciseType? {
        val name = exerciseName.lowercase()
        return when {
            "shoulder" in name -> RepCounter.ExerciseType.SHOULDER_FLEXION
            "wrist" in name || "finger" in name || "hand" in name -> RepCounter.ExerciseType.WRIST_BEND
            "elbow" in name -> RepCounter.ExerciseType.ELBOW_FLEXION
            else -> null
        }
    }

    companion object {
        private const val TAG = "ExerciseSessionViewModel"
        const val MAX_CALIBRATION_ATTEMPTS = 2
        private const val COUNTDOWN_SECONDS = 3
        private const val TICK_MS = 200L
        private val JOINT_TO_EXERCISE_TYPE = mapOf(
            "elbow" to RepCounter.ExerciseType.ELBOW_FLEXION,
            "shoulder" to RepCounter.ExerciseType.SHOULDER_FLEXION,
            "wrist" to RepCounter.ExerciseType.WRIST_BEND,
            "hand" to RepCounter.ExerciseType.WRIST_BEND,
            "finger" to RepCounter.ExerciseType.WRIST_BEND
        )
    }

    private fun initialFeedbackFor(assignedArm: RepCounter.ArmSide?): String {
        return assignedArm?.let { "Show your ${it.displayName()} arm and hand in frame" }
            ?: "Position yourself in frame"
    }
}

internal data class SessionValidation(val status: String, val reason: String)

/** Priority follows the first unmet prerequisite, then the observed rule outcome. */
internal fun sessionValidation(
    tracked: Boolean,
    repsCompleted: Int,
    hasRomTarget: Boolean,
    calibrated: Boolean,
    failedRuleFormReps: Int,
    unobservedRuleFormReps: Int
): SessionValidation = when {
    !tracked -> SessionValidation("unavailable", "not_tracked")
    repsCompleted == 0 -> SessionValidation("unavailable", "no_reps")
    !hasRomTarget -> SessionValidation("unavailable", "no_rom_target")
    !calibrated -> SessionValidation("limited", "uncalibrated")
    failedRuleFormReps > 0 -> SessionValidation("limited", "form_failed")
    unobservedRuleFormReps > 0 -> SessionValidation("limited", "form_not_observed")
    else -> SessionValidation("supported", "ok")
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
