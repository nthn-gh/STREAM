package com.tech.stream.ml

import android.content.Context
import android.os.SystemClock
import com.tech.stream.debug.StreamCal
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import com.tech.stream.util.SafeLog
import com.tech.stream.util.toTrackingMessage

class PoseLandmarkerHelper(
    private val context: Context,
    private val listener: PoseLandmarkerListener
) {

    private var poseLandmarker: PoseLandmarker? = null
    private val modelAsset = "pose_landmarker_heavy.task"
    private var activeDelegate = "none"
    private var fallbackReason = "none"

    init {
        val startedMs = SystemClock.uptimeMillis()
        setupPoseLandmarker()
        StreamCal.onModelInit("pose", modelAsset)
        StreamCal.onModelInit("pose_delegate", activeDelegate)
        StreamCal.onModelInit("pose_fallback_reason", fallbackReason)
        val finishedMs = SystemClock.uptimeMillis()
        StreamCal.onModelInit("pose_init_ms", (finishedMs - startedMs).toString())
        StreamCal.onModelInit("pose_init_finished_ms", finishedMs.toString())
    }

    private fun setupPoseLandmarker() {
        try {
            poseLandmarker = createPoseLandmarker(Delegate.GPU)
            activeDelegate = "GPU"
        } catch (gpuError: Exception) {
            SafeLog.warn(TAG, "pose GPU init failed; trying CPU", gpuError)
            fallbackReason = "GPU_INIT_${failureReason(gpuError)}"
            try {
                poseLandmarker = createPoseLandmarker(Delegate.CPU)
                activeDelegate = "CPU"
            } catch (cpuError: Exception) {
                SafeLog.warn(TAG, "pose CPU fallback init failed", cpuError)
                fallbackReason += ";CPU_INIT_${failureReason(cpuError)}"
                listener.onError(cpuError.toTrackingMessage())
            }
        }
    }

    private fun createPoseLandmarker(delegate: Delegate): PoseLandmarker {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath(modelAsset)
            .setDelegate(delegate)
            .build()

        val options = PoseLandmarker.PoseLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumPoses(1)
            .setMinPoseDetectionConfidence(0.5f)
            .setMinPosePresenceConfidence(0.5f)
            .setMinTrackingConfidence(0.5f)
            .setResultListener { result, input ->
                listener.onResults(result, input.height, input.width)
            }
            .setErrorListener { error ->
                SafeLog.warn(TAG, "pose model error", error)
                listener.onError(error.toTrackingMessage())
            }
            .build()

        return PoseLandmarker.createFromOptions(context, options)
    }

    private fun failureReason(error: Exception): String {
        val type = error.javaClass.simpleName.ifBlank { "Exception" }
        val causeType = error.cause?.javaClass?.simpleName?.takeIf { it.isNotBlank() }
        return if (causeType == null) type else "${type}_CAUSED_BY_$causeType"
    }

    fun detectLiveStream(mpImage: MPImage, timestampMs: Long) {
        try {
            poseLandmarker?.detectAsync(mpImage, timestampMs)
        } catch (e: Exception) {
            SafeLog.warn(TAG, "pose frame failed", e)
            listener.onError(e.toTrackingMessage())
        }
    }

    fun close() {
        poseLandmarker?.close()
        poseLandmarker = null
    }

    private companion object {
        const val TAG = "PoseLandmarkerHelper"
    }

    interface PoseLandmarkerListener {
        fun onResults(result: PoseLandmarkerResult, imageHeight: Int, imageWidth: Int)
        fun onError(error: String)
    }
}
