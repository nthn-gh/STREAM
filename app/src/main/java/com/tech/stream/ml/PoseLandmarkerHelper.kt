package com.tech.stream.ml

import android.content.Context
import com.tech.stream.debug.StreamCal
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult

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
                    listener.onError(error.message ?: "MediaPipe error")
                }
                .build()

            poseLandmarker = PoseLandmarker.createFromOptions(context, options)
        } catch (e: Exception) {
            listener.onError(e.message ?: "Unable to initialize pose detection")
        }
    }

    fun detectLiveStream(mpImage: MPImage, timestampMs: Long) {
        try {
            poseLandmarker?.detectAsync(mpImage, timestampMs)
        } catch (e: Exception) {
            listener.onError(e.message ?: "Unable to process camera frame")
        }
    }

    fun close() {
        poseLandmarker?.close()
        poseLandmarker = null
    }

    interface PoseLandmarkerListener {
        fun onResults(result: PoseLandmarkerResult, imageHeight: Int, imageWidth: Int)
        fun onError(error: String)
    }
}
