package com.tech.stream.ml

import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.MPImage
import com.tech.stream.debug.StreamCal

data class ProcessedLiveFrame(
    val mpImage: MPImage,
    val timestampMs: Long
)

fun ImageProxy.toProcessedLiveFrame(): ProcessedLiveFrame {
    // One call per frame, immediately before the frame goes to both models.
    StreamCal.onFrameInfo(width, height, imageInfo.rotationDegrees)
    StreamCal.onSubmit()
    val rotationDegrees = imageInfo.rotationDegrees.toFloat()
    val convertStart = StreamCal.nanoTime()
    val bitmap = toBitmap()
    val convertEnd = StreamCal.nanoTime()
    val matrix = Matrix().apply {
        postRotate(rotationDegrees)
    }

    val rotatedBitmap = Bitmap.createBitmap(
        bitmap,
        0,
        0,
        bitmap.width,
        bitmap.height,
        matrix,
        true
    )
    StreamCal.onPrep(convertEnd - convertStart, StreamCal.nanoTime() - convertEnd)

    return ProcessedLiveFrame(
        mpImage = BitmapImageBuilder(rotatedBitmap).build(),
        timestampMs = SystemClock.uptimeMillis()
    )
}
