package com.tech.stream.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult

// Connections between landmarks to draw the skeleton
private val POSE_CONNECTIONS = listOf(
    11 to 12, // shoulders
    11 to 13, 13 to 15, // left arm
    12 to 14, 14 to 16, // right arm
    11 to 23, 12 to 24, // torso sides
    23 to 24, // hips
    23 to 25, 25 to 27, // left leg
    24 to 26, 26 to 28  // right leg
)

@Composable
fun PoseOverlayCanvas(
    result: PoseLandmarkerResult?,
    imageWidth: Int,
    imageHeight: Int,
    isGoodForm: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        result?.landmarks()?.firstOrNull()?.let { landmarks ->
            val scaleX = size.width / imageHeight.toFloat()  // mirrored for front camera
            val scaleY = size.height / imageWidth.toFloat()

            val lineColor = if (isGoodForm) Color(0xFF10B981) else Color(0xFFEF4444)
            val dotColor = if (isGoodForm) Color(0xFF10B981) else Color(0xFFEF4444)

            // Draw skeleton connections
            POSE_CONNECTIONS.forEach { (startIdx, endIdx) ->
                if (startIdx < landmarks.size && endIdx < landmarks.size) {
                    val start = landmarks[startIdx]
                    val end = landmarks[endIdx]
                    drawLine(
                        color = lineColor,
                        start = Offset(
                            x = (1f - start.x()) * size.width,
                            y = start.y() * size.height
                        ),
                        end = Offset(
                            x = (1f - end.x()) * size.width,
                            y = end.y() * size.height
                        ),
                        strokeWidth = 4f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Draw landmark dots
            landmarks.forEach { landmark ->
                drawCircle(
                    color = dotColor,
                    radius = 8f,
                    center = Offset(
                        x = (1f - landmark.x()) * size.width,
                        y = landmark.y() * size.height
                    )
                )
            }
        }
    }
}