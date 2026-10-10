package com.tech.stream.ml

import android.content.Context
import com.tech.stream.debug.StreamCal
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult

class HandLandmarkerHelper(
    private val context: Context,
    private val listener: HandLandmarkerListener
) {

    private var handLandmarker: HandLandmarker? = null
    private val modelAsset = "hand_landmarker.task"

    init {
        setupHandLandmarker()
        StreamCal.onModelInit("hand", modelAsset)
    }

    private fun setupHandLandmarker() {
        try {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath(modelAsset)
                .build()

            val options = HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setNumHands(2)
                .setMinHandDetectionConfidence(0.5f)
                .setMinHandPresenceConfidence(0.5f)
                .setMinTrackingConfidence(0.5f)
                .setResultListener { result, input ->
                    listener.onResults(result, input.height, input.width)
                }
                .setErrorListener { error ->
                    listener.onError(error.message ?: "MediaPipe hand error")
                }
                .build()

            handLandmarker = HandLandmarker.createFromOptions(context, options)
        } catch (e: Exception) {
            listener.onError(e.message ?: "Unable to initialize hand tracking")
        }
    }

    fun detectLiveStream(mpImage: MPImage, timestampMs: Long) {
        try {
            handLandmarker?.detectAsync(mpImage, timestampMs)
        } catch (e: Exception) {
            listener.onError(e.message ?: "Unable to process hand landmarks")
        }
    }

    fun close() {
        handLandmarker?.close()
        handLandmarker = null
    }

    interface HandLandmarkerListener {
        fun onResults(result: HandLandmarkerResult, imageHeight: Int, imageWidth: Int)
        fun onError(error: String)
    }
}
