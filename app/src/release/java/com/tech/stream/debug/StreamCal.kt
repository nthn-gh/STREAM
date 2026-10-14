package com.tech.stream.debug

import android.content.Context
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import com.tech.stream.ml.BaselineCalibrator
import com.tech.stream.ml.RepCounter

/**
 * Release twin of the debug-only calibration telemetry: same API, no behavior, no logging, no state.
 * The real implementation lives in src/debug and is never compiled into a release build.
 */
@Suppress("UNUSED_PARAMETER")
object StreamCal {
    fun onSessionStart(
        context: Context,
        type: RepCounter.ExerciseType?,
        arm: RepCounter.ArmSide?,
        romMinDegrees: Double?
    ) = Unit

    fun onSessionEnd() = Unit
    fun onModelInit(kind: String, modelAsset: String) = Unit
    fun onCameraSelector(selector: CameraSelector, availableCameras: List<CameraInfo>) = Unit
    fun onFrameInfo(width: Int, height: Int, rotationDegrees: Int) = Unit
    fun nanoTime(): Long = 0L
    fun onPrep(convertNs: Long, rotateNs: Long) = Unit
    fun onSubmit() = Unit
    fun onPoseResult(result: PoseLandmarkerResult) = Unit
    fun onHandResult(result: HandLandmarkerResult) = Unit
    fun onAttemptStart() = Unit
    fun onCaptureBegin(calibrator: BaselineCalibrator, nowMs: Long) = Unit
    fun onCalibrationFrame(
        poseLandmarks: List<NormalizedLandmark>,
        handResult: HandLandmarkerResult?,
        observation: RepCounter.CalibrationObservation,
        counter: RepCounter
    ) = Unit

    fun onRepFrame(result: RepCounter.RepResult, counter: RepCounter) = Unit
    fun onAttemptDone(measurement: BaselineCalibrator.Measurement, thresholds: RepCounter.Thresholds?) = Unit
    fun onAttemptRejected(message: String, measurement: BaselineCalibrator.Measurement) = Unit
    fun onAttemptTimedOut(reason: BaselineCalibrator.FailureReason) = Unit
    fun onFallbackChosen(failedAttempts: Int) = Unit
}
