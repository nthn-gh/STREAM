package com.tech.stream.ml

import android.content.Context
import com.tech.stream.debug.StreamCal
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.core.BaseOptions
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
    private val modelAsset = "pose_landmarker_lite.task"

    init {
        setupPoseLandmarker()
        StreamCal.onModelInit("pose", modelAsset)
    }

    private fun setupPoseLandmarker() {
        try {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath(modelAsset)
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

            poseLandmarker = PoseLandmarker.createFromOptions(context, options)
        } catch (e: Exception) {
            SafeLog.warn(TAG, "pose init failed", e)
            listener.onError(e.toTrackingMessage())
        }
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
