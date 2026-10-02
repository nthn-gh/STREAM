package com.google.mediapipe.tasks.vision.handlandmarker

import com.google.mediapipe.formats.proto.LandmarkProto

/**
 * HandLandmarkerResult's factory is package-private and takes protos, so unit tests build
 * results from inside the same package.
 */
object TestHandResults {
    fun fromPoints(points: List<Pair<Float, Float>>): HandLandmarkerResult {
        val list = LandmarkProto.NormalizedLandmarkList.newBuilder().apply {
            points.forEach { (x, y) ->
                addLandmark(LandmarkProto.NormalizedLandmark.newBuilder().setX(x).setY(y).setZ(0f))
            }
        }.build()
        return HandLandmarkerResult.create(listOf(list), emptyList(), emptyList(), 0L)
    }
}
