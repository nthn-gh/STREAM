package com.tech.stream.ml

import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.MPImage

data class ProcessedLiveFrame(
    val mpImage: MPImage,
    val timestampMs: Long
)

fun ImageProxy.toProcessedLiveFrame(): ProcessedLiveFrame {
    val rotationDegrees = imageInfo.rotationDegrees.toFloat()
    val bitmap = toBitmap()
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

    return ProcessedLiveFrame(
        mpImage = BitmapImageBuilder(rotatedBitmap).build(),
        timestampMs = SystemClock.uptimeMillis()
    )
}
